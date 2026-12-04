import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { beforeEach, describe, expect, it } from 'vitest'
import { server } from '../../test/server.js'
import ChoresPage from './ChoresPage.jsx'

// Chore ids must be UUIDs: the frontend refuses to put anything else in a URL
const CHORE_1 = '0a1b2c3d-0000-4000-8000-000000000001'
const CHORE_2 = '0a1b2c3d-0000-4000-8000-000000000002'

const user = { id: 'u1', name: 'Inci', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

describe('ChoresPage', () => {
  // The page also loads housemates (for avatar colours) and the assignee of every chore
  beforeEach(() => {
    server.use(
      http.get('/houses/:houseId/housemates', () => HttpResponse.json([{ id: 'u1', name: 'Inci' }])),
      http.get('/houses/:houseId/chores/:choreId/assignee', () => HttpResponse.json({ id: 'u1', name: 'Inci' })),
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
      http.get('/houses/:houseId/chores/:choreId/assignee', () => HttpResponse.json({ id: 'u2', name: 'Justin' })),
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
      http.get('/houses/:houseId/chores/:choreId/assignee', ({ params }) =>
        params.choreId === CHORE_1
          ? new HttpResponse('Server error', { status: 500 })
          : HttpResponse.json({ id: 'u2', name: 'Justin' }),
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
      http.get('/houses/:houseId/chores/:choreId/assignee', ({ params }) => {
        if (params.choreId !== CHORE_2) tamperedRequested = true
        return HttpResponse.json({ id: 'u2', name: 'Justin' })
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
})
