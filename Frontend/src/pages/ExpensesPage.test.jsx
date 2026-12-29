import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw/http'
import { beforeEach, describe, expect, it } from 'vitest'
import { expenseTopicOf } from '../features/expenses/hooks/useExpenseUpdates.js'
import { FakeStompClient } from '../test/FakeStompClient.js'
import { server } from '../test/server.js'
import ExpensesPage from './ExpensesPage.jsx'

const JUSTIN = { id: 'u1', name: 'Justin' }
const MIA = { id: 'u2', name: 'Mia' }
const TOM = { id: 'u3', name: 'Tom' }
const user = { ...JUSTIN, houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

// Tom and Mia share the pizza; everyone shares the internet
const PIZZA = { id: 'e2', description: 'Pizza night', amountCents: 2750, category: 'TAKEAWAY', spentAt: '2026-11-25T18:30:00', paidBy: TOM, shares: [{ housemate: MIA, amountCents: 1375 }, { housemate: TOM, amountCents: 1375 }] }
const INTERNET = { id: 'e1', description: 'Internet', amountCents: 3400, category: 'BILLS', spentAt: '2026-11-24T09:00:00', paidBy: JUSTIN, shares: [{ housemate: JUSTIN, amountCents: 1134 }, { housemate: MIA, amountCents: 1133 }, { housemate: TOM, amountCents: 1133 }] }

function serveExpenses(expenses) {
  server.use(http.get('/houses/:houseId/expenses', () => HttpResponse.json(expenses)))
}

const listRegion = () => screen.getByRole('region', { name: 'All expenses' })

describe('ExpensesPage', () => {
  beforeEach(() => {
    server.use(http.get('/houses/:houseId/housemates', () => HttpResponse.json([JUSTIN, MIA, TOM])))
  })

  it('render_houseHasExpenses_showsWhatWhenWhoCategoryAndAmountInOrder', async () => {
    serveExpenses([PIZZA, INTERNET])

    render(<ExpensesPage user={user} />)

    const rows = await within(listRegion()).findAllByRole('listitem')
    expect(rows).toHaveLength(2)
    expect(within(rows[0]).getByText('Pizza night')).toBeInTheDocument()
    expect(within(rows[0]).getByText('Wed 25 Nov')).toBeInTheDocument()
    expect(within(rows[0]).getByText('Tom paid')).toBeInTheDocument()
    expect(within(rows[0]).getByText('Takeaway')).toBeInTheDocument()
    expect(within(rows[0]).getByText('€27.50')).toBeInTheDocument()
    expect(within(rows[1]).getByText('You paid')).toBeInTheDocument()
  })

  it('render_userTakesPart_showsNumberOfPeopleAndOwnShare', async () => {
    serveExpenses([INTERNET])

    render(<ExpensesPage user={user} />)

    const row = await within(listRegion()).findByRole('listitem')
    expect(row).toHaveTextContent('Tue 24 Nov, split 3 ways, your share €11.34')
  })

  it('render_userDoesNotTakePart_showsNoOwnShare', async () => {
    serveExpenses([PIZZA])

    render(<ExpensesPage user={user} />)

    const row = await within(listRegion()).findByRole('listitem')
    expect(row).toHaveTextContent('split 2 ways')
    expect(row).not.toHaveTextContent('your share')
  })

  it('render_noExpenses_showsEmptyState', async () => {
    serveExpenses([])

    render(<ExpensesPage user={user} />)

    expect(await screen.findByText('No expenses yet')).toBeInTheDocument()
  })

  it('render_backendFails_showsErrorInsteadOfEmptyState', async () => {
    server.use(http.get('/houses/:houseId/expenses', () => new HttpResponse('Something broke', { status: 500 })))

    render(<ExpensesPage user={user} />)

    expect(await screen.findByText('Something broke')).toBeInTheDocument()
    expect(screen.queryByText('No expenses yet')).not.toBeInTheDocument()
  })

  it('render_housematesFail_showsError', async () => {
    serveExpenses([])
    server.use(http.get('/houses/:houseId/housemates', () => new HttpResponse('No housemates', { status: 500 })))

    render(<ExpensesPage user={user} />)

    expect(await screen.findByText('No housemates')).toBeInTheDocument()
  })

  it('housemateLogsExpense_ourHouseTopicSaysChanged_reloadsWithoutRefresh', async () => {
    serveExpenses([INTERNET])
    render(<ExpensesPage user={user} />)
    FakeStompClient.latest().connect()
    await within(listRegion()).findByText('Internet')

    // Logged on another device
    serveExpenses([PIZZA, INTERNET])
    FakeStompClient.latest().receive(expenseTopicOf(user.houseId), 'changed')

    expect(await within(listRegion()).findByText('Pizza night')).toBeInTheDocument()
  })

  it('addExpense_success_showsItInTheList', async () => {
    const expenses = []
    server.use(
      http.get('/houses/:houseId/expenses', () => HttpResponse.json(expenses)),
      http.post('/houses/:houseId/expenses', () => {
        expenses.push(INTERNET)
        return HttpResponse.json(INTERNET, { status: 201 })
      }),
    )
    const person = userEvent.setup()
    render(<ExpensesPage user={user} />)
    await screen.findByText('No expenses yet')

    await person.type(screen.getByLabelText('What did you buy'), 'Internet')
    await person.type(screen.getByLabelText('Amount'), '34')
    await person.click(screen.getByRole('button', { name: 'Bills' }))
    await person.click(screen.getByRole('button', { name: 'Add expense' }))

    expect(await within(listRegion()).findByText('Internet')).toBeInTheDocument()
  })
})
