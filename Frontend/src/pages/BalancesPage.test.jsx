import { render, screen, within } from '@testing-library/react'
import { http, HttpResponse } from 'msw/http'
import { beforeEach, describe, expect, it } from 'vitest'
import { expenseTopicOf } from '../features/expenses/hooks/useExpenseUpdates.js'
import { FakeStompClient } from '../test/FakeStompClient.js'
import { server } from '../test/server.js'
import BalancesPage from './BalancesPage.jsx'

const JUSTIN = { id: 'u1', name: 'Justin' }
const MIA = { id: 'u2', name: 'Mia' }
const TOM = { id: 'u3', name: 'Tom' }
const SAM = { id: 'u4', name: 'Sam' }
const user = { ...JUSTIN, houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b' }

const debt = (from, to, amountCents) => ({ from, to, amountCents })

function serveBalances(debts) {
  server.use(http.get('/houses/:houseId/balances', () => HttpResponse.json(debts)))
}

const summary = () => screen.findByRole('region', { name: 'Your balance' })
const debtRows = async () => within(await screen.findByRole('region', { name: 'Who owes who' })).getAllByRole('listitem')
// The avatars are hidden from screen readers, so only the words and the amount count
const wordsOf = (row) => [...row.children].filter((child) => !child.ariaHidden).map((child) => child.textContent).join(' ')

describe('BalancesPage', () => {
  beforeEach(() => {
    server.use(
      http.get('/houses/:houseId/housemates', () => HttpResponse.json([JUSTIN, SAM, MIA, TOM])),
      // The page only looks at whether there are any expenses
      http.get('/houses/:houseId/expenses', () => HttpResponse.json([{ id: 'e1' }])),
    )
  })

  it('render_openAndSquareDebts_saysWhoOwesWhoWithOpenDebtsFirst', async () => {
    serveBalances([debt(MIA, JUSTIN, 788), debt(JUSTIN, TOM, 60)])

    render(<BalancesPage user={user} />)
    // Sam only shows up once the housemates are loaded
    await screen.findByText('You and Sam are square')

    expect((await debtRows()).map(wordsOf)).toEqual([
      'Mia owes you €7.88',
      'You owe Tom €0.60',
      'You and Sam are square €0.00',
    ])
  })

  it('render_debtBetweenTwoOthers_isNotShown', async () => {
    serveBalances([debt(MIA, JUSTIN, 788), debt(MIA, TOM, 849)])

    render(<BalancesPage user={user} />)

    expect((await debtRows())[0]).toHaveTextContent('Mia owes you')
    expect(screen.queryByText('€8.49')).not.toBeInTheDocument()
  })

  it.each([
    ['more owed to you', [debt(MIA, JUSTIN, 788), debt(JUSTIN, TOM, 60)], '€7.28', 'You get back'],
    ['you owe more', [debt(MIA, JUSTIN, 60), debt(JUSTIN, TOM, 788)], '€7.28', 'You owe'],
    ['both the same', [debt(MIA, JUSTIN, 500), debt(JUSTIN, TOM, 500)], '€0.00', 'All square'],
    ['no open debts', [], '€0.00', 'All square'],
  ])('render_%s_showsTheTotalWithWords', async (_, debts, amount, words) => {
    serveBalances(debts)

    render(<BalancesPage user={user} />)

    const card = await summary()
    expect(within(card).getByText(amount)).toBeInTheDocument()
    expect(within(card).getByText(words)).toBeInTheDocument()
  })

  it('render_noExpenses_showsEmptyState', async () => {
    serveBalances([])
    server.use(http.get('/houses/:houseId/expenses', () => HttpResponse.json([])))

    render(<BalancesPage user={user} />)

    expect(await screen.findByText('No balances yet')).toBeInTheDocument()
    expect(screen.queryByText('All square')).not.toBeInTheDocument()
  })

  it('render_backendFails_showsError', async () => {
    server.use(http.get('/houses/:houseId/balances', () => new HttpResponse('Something broke', { status: 500 })))

    render(<BalancesPage user={user} />)

    expect(await screen.findByText('Something broke')).toBeInTheDocument()
  })

  it('housemateLogsExpense_ourHouseTopicSaysChanged_reloadsWithoutRefresh', async () => {
    serveBalances([debt(MIA, JUSTIN, 788)])
    render(<BalancesPage user={user} />)
    FakeStompClient.latest().connect()
    expect(within(await summary()).getByText('€7.88')).toBeInTheDocument()

    // Logged on another device
    serveBalances([debt(MIA, JUSTIN, 1000)])
    FakeStompClient.latest().receive(expenseTopicOf(user.houseId), 'changed')

    expect(await within(await summary()).findByText('€10.00')).toBeInTheDocument()
  })
})
