import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { beforeEach, describe, expect, it } from 'vitest'
import { server } from '../test/server.js'
import CalendarPage from './CalendarPage.jsx'

const CHORE_1 = '0a1b2c3d-0000-4000-8000-000000000001'
const CHORE_2 = '0a1b2c3d-0000-4000-8000-000000000002'
const user = { id: 'u1', name: 'Inci', houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }
const INCI = { id: 'u1', name: 'Inci' }
const TOM = { id: 'u2', name: 'Tom' }
const LISA = { id: 'u3', name: 'Lisa' }
// Tuesday 15 December 2026
const TODAY = new Date(2026, 11, 15, 12, 0)

function turnOf(assignee, dueAt, changes = {}) {
  return { assignee, reason: 'FEWEST_OF_THIS_CHORE', assigneeTimesDone: 0, dueAt, status: 'OPEN', previousPeriodMissed: false, ...changes }
}

// A fake backend: dishes is Inci's (due 18 Dec), vacuum is Tom's (due 21 Dec), both weekly
function fakeBackend({ chores, turns, completions }) {
  server.use(
    http.get('/houses/:houseId/chores', () => HttpResponse.json(chores)),
    http.get('/houses/:houseId/chores/:choreId/turn', ({ params }) => HttpResponse.json(turns[params.choreId])),
    http.get('/houses/:houseId/chore-completions', () => HttpResponse.json(completions)),
  )
}

const CHORES = [
  { id: CHORE_1, name: 'dishes', intervalDays: 7, effort: 1 },
  { id: CHORE_2, name: 'vacuum', intervalDays: 7, effort: 2 },
]
const TURNS = {
  [CHORE_1]: turnOf(INCI, '2026-12-18T10:00:00'),
  [CHORE_2]: turnOf(TOM, '2026-12-21T10:00:00'),
}
const COMPLETIONS = [
  { id: 'x1', choreId: CHORE_2, choreName: 'vacuum', completedAt: '2026-12-07T19:30:00', assignedTo: TOM, doneBy: LISA },
]

// The calendar day whose screen reader label starts with e.g. "Fri 18 Dec"
async function findDay(label) {
  const time = await screen.findByText(new RegExp(`^${label}`))
  return time.closest('li')
}

describe('CalendarPage', () => {
  beforeEach(() => {
    server.use(http.get('/houses/:houseId/housemates', () => HttpResponse.json([INCI, TOM, LISA])))
  })

  it('render_anyMonth_showsMonthAndYearAsTitle', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: COMPLETIONS })

    render(<CalendarPage user={user} today={TODAY} />)

    expect(await screen.findByRole('heading', { level: 1, name: 'December 2026' })).toBeInTheDocument()
  })

  it('render_today_marksTodaysDate', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: COMPLETIONS })

    render(<CalendarPage user={user} today={TODAY} />)

    const today = await findDay('Tue 15 Dec')
    expect(today).toHaveAttribute('aria-current', 'date')
    expect(within(today).getByText(/today/)).toBeInTheDocument()
  })

  it('render_ownOpenTurn_showsYourTurnOnDueDay', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: [] })

    render(<CalendarPage user={user} today={TODAY} />)

    const day = await findDay('Fri 18 Dec')
    expect(await within(day).findByText('Your turn')).toBeInTheDocument()
    expect(within(day).getByText('dishes')).toBeInTheDocument()
  })

  it('render_housematesOpenTurn_showsTheirNameOnDueDay', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: [] })

    render(<CalendarPage user={user} today={TODAY} />)

    const day = await findDay('Mon 21 Dec')
    expect(await within(day).findByText("Tom's turn")).toBeInTheDocument()
  })

  it('render_laterPeriod_showsComingUpWithoutAName', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: [] })

    render(<CalendarPage user={user} today={TODAY} />)

    const day = await findDay('Fri 25 Dec')
    expect(await within(day).findByText('Nobody picked yet')).toBeInTheDocument()
    expect(within(day).queryByText(/Inci|Tom|turn/)).not.toBeInTheDocument()
  })

  it('render_completionCoveredForHousemate_showsWhoDidItAndWhoWasCovered', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: COMPLETIONS })

    render(<CalendarPage user={user} today={TODAY} />)

    const day = await findDay('Mon 7 Dec')
    expect(await within(day).findByText('Done by Lisa, covered for Tom')).toBeInTheDocument()
  })

  it('render_doneTurn_showsNoDueEntry', async () => {
    fakeBackend({ chores: CHORES, turns: { ...TURNS, [CHORE_1]: turnOf(INCI, '2026-12-18T10:00:00', { status: 'DONE' }) }, completions: [] })

    render(<CalendarPage user={user} today={TODAY} />)

    expect(await within(await findDay('Mon 21 Dec')).findByText("Tom's turn")).toBeInTheDocument()
    expect(within(await findDay('Fri 18 Dec')).queryByText('dishes')).not.toBeInTheDocument()
  })

  it('nextMonth_clicked_showsJanuaryWithComingUpDates', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: COMPLETIONS })
    const person = userEvent.setup()
    render(<CalendarPage user={user} today={TODAY} />)
    await findDay('Fri 18 Dec')

    await person.click(screen.getByRole('button', { name: 'Next month' }))

    expect(screen.getByRole('heading', { level: 1, name: 'January 2027' })).toBeInTheDocument()
    expect(within(await findDay('Fri 1 Jan')).getByText('dishes')).toBeInTheDocument()
  })

  it('previousMonthThenToday_clicked_goesBackToThisMonth', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: COMPLETIONS })
    const person = userEvent.setup()
    render(<CalendarPage user={user} today={TODAY} />)
    await findDay('Fri 18 Dec')

    await person.click(screen.getByRole('button', { name: 'Previous month' }))
    expect(screen.getByRole('heading', { level: 1, name: 'November 2026' })).toBeInTheDocument()
    expect(screen.getByText('Nothing on the calendar this month.')).toBeInTheDocument()
    await person.click(screen.getByRole('button', { name: 'Today' }))

    expect(screen.getByRole('heading', { level: 1, name: 'December 2026' })).toBeInTheDocument()
  })

  it('render_houseHasNoChores_showsEmptyState', async () => {
    fakeBackend({ chores: [], turns: {}, completions: [] })

    render(<CalendarPage user={user} today={TODAY} />)

    expect(await screen.findByText('No chores yet')).toBeInTheDocument()
    expect(screen.getByText('Add a chore on the Chores page and its due dates show up here.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /chore/i })).not.toBeInTheDocument()
  })

  it('render_historyFails_showsErrorMessage', async () => {
    fakeBackend({ chores: CHORES, turns: TURNS, completions: [] })
    server.use(http.get('/houses/:houseId/chore-completions', () => new HttpResponse('Something broke', { status: 500 })))

    render(<CalendarPage user={user} today={TODAY} />)

    expect(await screen.findByText('Something broke')).toBeInTheDocument()
  })
})
