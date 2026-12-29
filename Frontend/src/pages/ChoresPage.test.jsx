import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { beforeEach, describe, expect, it } from 'vitest'
import { choreTopicOf } from '../features/chores/hooks/useChoreUpdates.js'
import { FakeStompClient } from '../test/FakeStompClient.js'
import { server } from '../test/server.js'
import ChoresPage from './ChoresPage.jsx'

// Chore ids must be UUIDs: the frontend refuses to put anything else in a URL
const CHORE_1 = '0a1b2c3d-0000-4000-8000-000000000001'
const CHORE_2 = '0a1b2c3d-0000-4000-8000-000000000002'

const user = { id: 'u1', name: 'Inci', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

// The current period of a chore, as GET /houses/{h}/chores/{c}/turn returns it
function turnOf(assignee, changes = {}) {
  return {
    assignee,
    reason: 'FEWEST_OF_THIS_CHORE',
    assigneeTimesDone: 0,
    periodStart: '2026-12-07T10:00:00',
    dueAt: '2026-12-14T10:00:00',
    status: 'OPEN',
    previousPeriodMissed: false,
    ...changes,
  }
}

const INCI = { id: 'u1', name: 'Inci' }
const JUSTIN = { id: 'u2', name: 'Justin' }

describe('ChoresPage', () => {
  // The page also loads housemates (for avatar colours), the current turn of every chore and the history
  beforeEach(() => {
    server.use(
      http.get('/houses/:houseId/housemates', () => HttpResponse.json([{ id: 'u1', name: 'Inci' }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turnOf({ id: 'u1', name: 'Inci' }))),
      http.get('/houses/:houseId/chore-completions', () => HttpResponse.json([])),
    )
  })

  it('render_houseHasChores_showsARowPerChoreWithIntervalAndEffort', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () =>
        HttpResponse.json([
          { id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 },
          { id: CHORE_2, name: 'vacuum', intervalDays: 3, effort: 3 },
        ]),
      ),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Every day')).toBeInTheDocument()
    expect(within(dishes).getByAltText('Effort 2 of 3')).toBeInTheDocument()
    const vacuum = screen.getByRole('row', { name: /vacuum/ })
    expect(within(vacuum).getByText('Every 3 days')).toBeInTheDocument()
  })

  it('render_assignedToCurrentUser_showsYouAsNextUp', async () => {
    server.use(http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 }])))

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(await within(dishes).findByText('You')).toBeInTheDocument()
  })

  it('render_assignedToHousemate_showsTheirNameAsNextUp', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turnOf({ id: 'u2', name: 'Justin' }))),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(await within(dishes).findByText('Justin')).toBeInTheDocument()
  })

  it('render_oneAssigneeLookupFails_showsUnknownForThatChoreOnly', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () =>
        HttpResponse.json([
          { id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 },
          { id: CHORE_2, name: 'vacuum', intervalDays: 3, effort: 3 },
        ]),
      ),
      http.get('/houses/:houseId/chores/:choreId/turn', ({ params }) =>
        params.choreId === CHORE_1
          ? new HttpResponse('Server error', { status: 500 })
          : HttpResponse.json(turnOf({ id: 'u2', name: 'Justin' })),
      ),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Unknown')).toBeInTheDocument()
    const vacuum = screen.getByRole('row', { name: /vacuum/ })
    expect(within(vacuum).getByText('Justin')).toBeInTheDocument()
    expect(screen.queryByText('Server error')).not.toBeInTheDocument()
  })

  // A tampered id is never put in a URL, and only that chore's assignee is missing
  it('render_choreIdIsNotUuid_showsUnknownForThatChoreAndKeepsOthers', async () => {
    let tamperedRequested = false
    server.use(
      http.get('/houses/:houseId/chores', () =>
        HttpResponse.json([
          { id: '../../admin', name: 'dishes', intervalDays: 1, effort: 2 },
          { id: CHORE_2, name: 'vacuum', intervalDays: 3, effort: 3 },
        ]),
      ),
      http.get('/houses/:houseId/chores/:choreId/turn', ({ params }) => {
        if (params.choreId !== CHORE_2) tamperedRequested = true
        return HttpResponse.json(turnOf({ id: 'u2', name: 'Justin' }))
      }),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Unknown')).toBeInTheDocument()
    expect(await within(screen.getByRole('row', { name: /vacuum/ })).findByText('Justin')).toBeInTheDocument()
    expect(tamperedRequested).toBe(false)
  })

  it('addChore_notClicked_formIsHidden', async () => {
    server.use(http.get('/houses/:houseId/chores', () => HttpResponse.json([])))

    render(<ChoresPage user={user} />)

    expect(await screen.findByText(/No chores yet/)).toBeInTheDocument()
    expect(screen.queryByLabelText('Chore name')).not.toBeInTheDocument()
  })

  it('createChore_success_reloadsTableWithNewChoreAndClosesForm', async () => {
    const chores = []
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json(chores)),
      http.post('/houses/:houseId/chores', async ({ request }) => {
        const body = await request.json()
        const chore = { id: CHORE_1, ...body, name: body.name.toLowerCase() }
        chores.push(chore)
        return HttpResponse.json(chore, { status: 201 })
      }),
    )
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(screen.getByRole('button', { name: 'Add chore' }))
    await person.type(screen.getByLabelText('Chore name'), 'Dishes')
    await person.type(screen.getByLabelText('Repeat every (days)'), '1')
    await person.type(screen.getByLabelText('Effort (1-3)'), '2')
    await person.click(screen.getByRole('button', { name: 'Create chore' }))

    expect(await screen.findByRole('row', { name: /dishes/ })).toBeInTheDocument()
    expect(screen.queryByLabelText('Chore name')).not.toBeInTheDocument()
  })

  it('render_backendFails_showsErrorMessage', async () => {
    server.use(http.get('/houses/:houseId/chores', () => new HttpResponse('No house found with id: 6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b', { status: 404 })))

    render(<ChoresPage user={user} />)

    expect(await screen.findByText('No house found with id: 6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b')).toBeInTheDocument()
  })

  // ---------- turn status, completion, cover and swap ----------

  // A small fake backend for one dishes chore: completions and swaps change what /turn returns next
  function fakeChoreBackend(assignee) {
    const requests = { completions: [], swaps: [] }
    let turn = turnOf(assignee)
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 7, effort: 2 }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turn)),
      http.post('/houses/:houseId/chores/:choreId/completions', async ({ request }) => {
        const body = await request.json()
        requests.completions.push(body)
        turn = { ...turn, status: 'DONE' }
        return HttpResponse.json({ id: 'c1', choreId: CHORE_1, assignedTo: turn.assignee, doneBy: { id: body.doneById } }, { status: 201 })
      }),
      http.post('/houses/:houseId/chores/:choreId/swaps', async ({ request }) => {
        requests.swaps.push(await request.json())
        turn = turnOf(JUSTIN, { reason: 'SWAPPED_IN' })
        return HttpResponse.json(JUSTIN, { status: 201 })
      }),
    )
    return requests
  }

  it('render_openTurn_showsDueDateAndReason', async () => {
    fakeChoreBackend(INCI)

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Due Mon 14 Dec')).toBeInTheDocument()
    expect(within(dishes).getByText('Never done it yet')).toBeInTheDocument()
  })

  it('render_turnDone_showsDoneAndNoButtons', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 7, effort: 2 }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turnOf(INCI, { status: 'DONE' }))),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Done')).toBeInTheDocument()
    expect(within(dishes).queryByRole('button')).not.toBeInTheDocument()
  })

  it('render_previousPeriodMissed_showsMissedLastTime', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 7, effort: 2 }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turnOf(INCI, { previousPeriodMissed: true }))),
    )

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByText('Missed last time')).toBeInTheDocument()
  })

  it('render_assignedToCurrentUser_offersMarkDoneAndSwapButNotCover', async () => {
    fakeChoreBackend(INCI)

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByRole('button', { name: 'Mark done' })).toBeInTheDocument()
    expect(within(dishes).getByRole('button', { name: "Can't do it" })).toBeInTheDocument()
    expect(within(dishes).queryByRole('button', { name: 'I did it' })).not.toBeInTheDocument()
  })

  it('render_assignedToHousemate_offersOnlyCover', async () => {
    fakeChoreBackend(JUSTIN)

    render(<ChoresPage user={user} />)

    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(within(dishes).getByRole('button', { name: 'I did it' })).toBeInTheDocument()
    expect(within(dishes).queryByRole('button', { name: 'Mark done' })).not.toBeInTheDocument()
    expect(within(dishes).queryByRole('button', { name: "Can't do it" })).not.toBeInTheDocument()
  })

  it('markDone_assignee_sendsCurrentUserAsDoneByAndShowsDone', async () => {
    const requests = fakeChoreBackend(INCI)
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(await screen.findByRole('button', { name: 'Mark done' }))

    const dishes = screen.getByRole('row', { name: /dishes/ })
    expect(await within(dishes).findByText('Done')).toBeInTheDocument()
    expect(requests.completions).toEqual([{ doneById: 'u1' }])
  })

  // Covering: the logged-in user did a housemate's chore, so they are sent as doneBy and get the credit
  it('coverForHousemate_clickIDidIt_sendsCurrentUserAsDoneBy', async () => {
    const requests = fakeChoreBackend(JUSTIN)
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(await screen.findByRole('button', { name: 'I did it' }))

    expect(await screen.findByText('Done')).toBeInTheDocument()
    expect(requests.completions).toEqual([{ doneById: 'u1' }])
  })

  it('swap_assigneeClicksCantDoIt_sendsRequestAndShowsNewAssignee', async () => {
    const requests = fakeChoreBackend(INCI)
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(await screen.findByRole('button', { name: "Can't do it" }))

    const dishes = screen.getByRole('row', { name: /dishes/ })
    expect(await within(dishes).findByText('Justin')).toBeInTheDocument()
    expect(within(dishes).getByText('Took over after a swap')).toBeInTheDocument()
    expect(requests.swaps).toEqual([{ requestedById: 'u1' }])
  })

  it('housemateSwapsOnTheirPhone_ourHouseTopicSaysChanged_reloadsWithoutRefresh', async () => {
    let assignee = INCI
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([{ id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 }])),
      http.get('/houses/:houseId/chores/:choreId/turn', () => HttpResponse.json(turnOf(assignee))),
    )
    render(<ChoresPage user={user} />)
    FakeStompClient.latest().connect()
    const dishes = await screen.findByRole('row', { name: /dishes/ })
    expect(await within(dishes).findByText('You')).toBeInTheDocument()

    // Swapped on another device
    assignee = JUSTIN
    FakeStompClient.latest().receive(choreTopicOf(user.houseId), 'changed')

    expect(await within(dishes).findByText('Justin')).toBeInTheDocument()
  })

  it('markDone_backendRejects_showsMessageAndKeepsChoreOpen', async () => {
    fakeChoreBackend(INCI)
    server.use(
      http.post('/houses/:houseId/chores/:choreId/completions', () =>
        new HttpResponse('Chore dishes is already done for the period ending 2026-12-14T10:00', { status: 409 }),
      ),
    )
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(await screen.findByRole('button', { name: 'Mark done' }))

    expect(await screen.findByText('Chore dishes is already done for the period ending 2026-12-14T10:00')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Mark done' })).toBeEnabled()
  })

  // The buttons are disabled while the request runs, so a double click can't send it twice
  it('markDone_requestRunning_disablesTheRowsButtons', async () => {
    fakeChoreBackend(INCI)
    let finish
    server.use(
      http.post('/houses/:houseId/chores/:choreId/completions', async () => {
        await new Promise((resolve) => {
          finish = resolve
        })
        return HttpResponse.json({}, { status: 201 })
      }),
    )
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)

    await person.click(await screen.findByRole('button', { name: 'Mark done' }))

    expect(screen.getByRole('button', { name: 'Mark done' })).toBeDisabled()
    expect(screen.getByRole('button', { name: "Can't do it" })).toBeDisabled()
    finish()
  })

  // ---------- history ----------

  // History filters put ids in the query string, so these housemates need UUIDs
  const TOM = { id: '0a1b2c3d-0000-4000-8000-0000000000a1', name: 'Tom' }
  const LISA = { id: '0a1b2c3d-0000-4000-8000-0000000000a2', name: 'Lisa' }

  // One entry as GET /houses/{h}/chore-completions returns it
  function completionOf(id, choreId, choreName, completedAt, assignedTo, doneBy) {
    return { id, choreId, choreName, completedAt, assignedTo, doneBy }
  }

  const DISHES_BY_LISA_FOR_TOM = completionOf('c1', CHORE_1, 'dishes', '2026-12-14T19:30:00', TOM, LISA)
  const VACUUM_BY_TOM = completionOf('c2', CHORE_2, 'vacuum', '2026-11-02T09:00:00', TOM, TOM)

  // Filters the fake history like the backend does, and remembers every query it was sent
  function fakeHistoryBackend(completions) {
    const queries = []
    server.use(
      http.get('/houses/:houseId/housemates', () => HttpResponse.json([TOM, LISA])),
      http.get('/houses/:houseId/chores', () =>
        HttpResponse.json([
          { id: CHORE_1, name: 'dishes', intervalDays: 1, effort: 2 },
          { id: CHORE_2, name: 'vacuum', intervalDays: 7, effort: 3 },
        ]),
      ),
      http.get('/houses/:houseId/chore-completions', ({ request }) => {
        const params = new URL(request.url).searchParams
        queries.push(params.toString())
        return HttpResponse.json(
          completions.filter(
            (completion) =>
              (!params.get('choreId') || completion.choreId === params.get('choreId')) &&
              (!params.get('doneById') || completion.doneBy.id === params.get('doneById')),
          ),
        )
      }),
    )
    return queries
  }

  function historyRegion() {
    return screen.getByRole('region', { name: 'History' })
  }

  // Waits for the option first, because the housemates and chores load after the select is shown
  async function chooseOption(person, filter, optionName) {
    await screen.findByRole('option', { name: optionName })
    await person.selectOptions(screen.getByRole('combobox', { name: filter }), optionName)
  }

  it('history_houseHasCompletions_showsChoreWhoAndWhenNewestFirst', async () => {
    fakeHistoryBackend([DISHES_BY_LISA_FOR_TOM, VACUUM_BY_TOM])

    render(<ChoresPage user={user} />)

    const table = await within(historyRegion()).findByRole('table', { name: 'Completed chores, newest first' })
    const rows = within(table).getAllByRole('row').slice(1)
    expect(rows).toHaveLength(2)
    expect(within(rows[0]).getByText('dishes')).toBeInTheDocument()
    expect(within(rows[0]).getByText('Lisa')).toBeInTheDocument()
    expect(within(rows[0]).getByText('Mon 14 Dec, 19:30')).toBeInTheDocument()
    expect(within(rows[1]).getByText('vacuum')).toBeInTheDocument()
    expect(within(rows[1]).getByText('Tom')).toBeInTheDocument()
    expect(within(rows[1]).getByText('Mon 2 Nov, 09:00')).toBeInTheDocument()
  })

  it('history_doneByDiffersFromAssignee_showsCoveredForAssignee', async () => {
    fakeHistoryBackend([DISHES_BY_LISA_FOR_TOM, VACUUM_BY_TOM])

    render(<ChoresPage user={user} />)

    const rows = (await within(historyRegion()).findAllByRole('row')).slice(1)
    expect(within(rows[0]).getByText('Covered for Tom')).toBeInTheDocument()
    expect(within(rows[1]).queryByText(/Covered for/)).not.toBeInTheDocument()
  })

  it('history_noAssignee_showsNoCoveredText', async () => {
    fakeHistoryBackend([completionOf('c3', CHORE_1, 'dishes', '2026-12-14T19:30:00', null, LISA)])

    render(<ChoresPage user={user} />)

    const table = await within(historyRegion()).findByRole('table')
    expect(within(table).getByText('Lisa')).toBeInTheDocument()
    expect(within(table).queryByText(/Covered for/)).not.toBeInTheDocument()
  })

  it('history_noCompletions_showsEmptyStateWithoutButton', async () => {
    fakeHistoryBackend([])

    render(<ChoresPage user={user} />)

    expect(await within(historyRegion()).findByText('No completed chores yet')).toBeInTheDocument()
    expect(within(historyRegion()).getByText('When someone marks a chore as done, it shows up here.')).toBeInTheDocument()
    expect(within(historyRegion()).queryByRole('button')).not.toBeInTheDocument()
    expect(within(historyRegion()).queryByRole('table')).not.toBeInTheDocument()
  })

  it('history_filterByHousemate_sendsDoneByIdAndShowsOnlyTheirChores', async () => {
    const queries = fakeHistoryBackend([DISHES_BY_LISA_FOR_TOM, VACUUM_BY_TOM])
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)
    await within(historyRegion()).findByText('vacuum')

    await chooseOption(person, 'Done by', 'Lisa')

    await waitFor(() => expect(within(historyRegion()).queryByText('vacuum')).not.toBeInTheDocument())
    expect(within(historyRegion()).getByText('dishes')).toBeInTheDocument()
    expect(queries).toContain(`doneById=${LISA.id}`)
  })

  it('history_filterByHousemateAndChore_sendsBothFilters', async () => {
    const queries = fakeHistoryBackend([DISHES_BY_LISA_FOR_TOM, VACUUM_BY_TOM])
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)
    await within(historyRegion()).findByText('vacuum')

    await chooseOption(person, 'Done by', 'Tom')
    await chooseOption(person, 'Chore', 'Dishes')

    expect(await within(historyRegion()).findByText('No completed chores match these filters')).toBeInTheDocument()
    expect(queries).toContain(`choreId=${CHORE_1}&doneById=${TOM.id}`)
  })

  it('history_filtersReset_offersAllHousematesAndAllChores', async () => {
    fakeHistoryBackend([])

    render(<ChoresPage user={user} />)

    const doneBy = await screen.findByRole('combobox', { name: 'Done by' })
    expect(doneBy).toHaveDisplayValue('All housemates')
    expect(screen.getByRole('combobox', { name: 'Chore' })).toHaveDisplayValue('All chores')
    expect(await within(doneBy).findByRole('option', { name: 'Lisa' })).toBeInTheDocument()
  })

  it('history_backendFails_showsErrorMessage', async () => {
    server.use(
      http.get('/houses/:houseId/chores', () => HttpResponse.json([])),
      http.get('/houses/:houseId/chore-completions', () => new HttpResponse('Something broke', { status: 500 })),
    )

    render(<ChoresPage user={user} />)

    expect(await within(historyRegion()).findByText('Something broke')).toBeInTheDocument()
  })

  // A tampered housemate id is refused before any request goes out
  it('history_filterIdIsNotUuid_neverSendsItAndShowsError', async () => {
    const queries = fakeHistoryBackend([])
    server.use(http.get('/houses/:houseId/housemates', () => HttpResponse.json([{ id: '../../admin', name: 'Mallory' }])))
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)
    await within(historyRegion()).findByText('No completed chores yet')

    await chooseOption(person, 'Done by', 'Mallory')

    expect(await within(historyRegion()).findByText('../../admin is not a valid housemate ID')).toBeInTheDocument()
    expect(queries.every((query) => !query.includes('admin'))).toBe(true)
  })

  it('history_choreMarkedDone_reloadsHistory', async () => {
    const completions = []
    fakeChoreBackend(INCI)
    server.use(
      http.get('/houses/:houseId/chore-completions', () => HttpResponse.json(completions)),
      http.post('/houses/:houseId/chores/:choreId/completions', () => {
        completions.push(completionOf('c9', CHORE_1, 'dishes', '2026-12-14T19:30:00', INCI, INCI))
        return HttpResponse.json({}, { status: 201 })
      }),
    )
    const person = userEvent.setup()
    render(<ChoresPage user={user} />)
    await within(historyRegion()).findByText('No completed chores yet')

    await person.click(await screen.findByRole('button', { name: 'Mark done' }))

    expect(await within(historyRegion()).findByText('Mon 14 Dec, 19:30')).toBeInTheDocument()
  })
})
