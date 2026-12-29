import { useState } from 'react'
import Card from '../components/common/Card.jsx'
import PageHeader from '../components/layout/PageHeader.jsx'
import ExpenseForm from '../features/expenses/components/ExpenseForm.jsx'
import ExpenseList from '../features/expenses/components/ExpenseList.jsx'
import { useExpenseUpdates } from '../features/expenses/hooks/useExpenseUpdates.js'
import { useExpenses } from '../features/expenses/hooks/useExpenses.js'
import { useHousemates } from '../features/housemates/hooks/useHousemates.js'
import styles from './MoneyPage.module.css'

function ExpensesPage({ user }) {
  // Bumping this makes useExpenses fetch again, so a new expense shows up in the list
  const [reloadKey, setReloadKey] = useState(0)
  const reload = () => setReloadKey((key) => key + 1)
  const { expenses, error } = useExpenses(user.houseId, reloadKey)
  // Reload when a housemate logs an expense
  useExpenseUpdates(user.houseId, reload)
  const { housemates, error: housematesError } = useHousemates(user.houseId)

  return (
    <>
      <PageHeader
        eyebrow="Money"
        title="Expenses"
        description="Log what you paid for the house. The split is shown before you save."
      />

      <div className={styles.columns}>
        <Card aria-labelledby="all-expenses-title">
          <h2 id="all-expenses-title" className={styles.title}>
            All expenses
          </h2>
          {error && <p className="error">{error}</p>}
          {!error && expenses && (
            <ExpenseList expenses={expenses} housemates={housemates} currentUserId={user.id} />
          )}
        </Card>

        <div>
          {housematesError && <p className="error">{housematesError}</p>}
          <ExpenseForm user={user} housemates={housemates} onSuccess={reload} />
        </div>
      </div>
    </>
  )
}

export default ExpensesPage
