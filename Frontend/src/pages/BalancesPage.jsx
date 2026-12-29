import { useState } from 'react'
import Card from '../components/common/Card.jsx'
import EmptyState from '../components/common/EmptyState.jsx'
import PageHeader from '../components/layout/PageHeader.jsx'
import BalanceSummary from '../features/balances/components/BalanceSummary.jsx'
import DebtList from '../features/balances/components/DebtList.jsx'
import { useBalances } from '../features/balances/hooks/useBalances.js'
import { myBalances, myTotal } from '../features/balances/myBalances.js'
import { useExpenseUpdates } from '../features/expenses/hooks/useExpenseUpdates.js'
import { useExpenses } from '../features/expenses/hooks/useExpenses.js'
import { useHousemates } from '../features/housemates/hooks/useHousemates.js'
import styles from './MoneyPage.module.css'

function BalancesPage({ user }) {
  // Bumping this makes the balances load again
  const [reloadKey, setReloadKey] = useState(0)
  const { debts, error } = useBalances(user.houseId, reloadKey)
  // Only to tell "no expenses yet" apart from "everyone is square"
  const { expenses, error: expensesError } = useExpenses(user.houseId, reloadKey)
  const { housemates, error: housematesError } = useHousemates(user.houseId)
  // Reload when a housemate logs an expense
  useExpenseUpdates(user.houseId, () => setReloadKey((key) => key + 1))

  const problem = error ?? expensesError ?? housematesError
  const loaded = !problem && debts !== null && expenses !== null

  return (
    <>
      <PageHeader eyebrow="Money" title="Balances" description="See who owes you and who you owe." />

      {problem && <p className="error">{problem}</p>}
      {loaded && expenses.length === 0 && (
        <EmptyState title="No balances yet">Log an expense and you see here who owes who.</EmptyState>
      )}
      {loaded && expenses.length > 0 && (
        <Balances rows={myBalances(debts, housemates, user.id)} housemates={housemates} user={user} />
      )}
    </>
  )
}

function Balances({ rows, housemates, user }) {
  return (
    <div className={styles.columns}>
      <Card aria-labelledby="debts-title">
        <h2 id="debts-title" className={styles.title}>
          Who owes who
        </h2>
        <DebtList rows={rows} housemates={housemates} user={user} />
      </Card>
      <Card aria-labelledby="your-balance-title">
        <h2 id="your-balance-title" className={styles.title}>
          Your balance
        </h2>
        <BalanceSummary cents={myTotal(rows)} />
      </Card>
    </div>
  )
}

export default BalancesPage
