import Amount from '../../../components/common/Amount.jsx'
import Avatar from '../../../components/common/Avatar.jsx'
import EmptyState from '../../../components/common/EmptyState.jsx'
import { displayName } from '../../../utils/displayName.js'
import { formatDay } from '../../../utils/formatDate.js'
import { housemateColor } from '../../../utils/personColor.js'
import { splitLabel } from '../splitLabel.js'
import CategoryChip from './CategoryChip.jsx'
import styles from './ExpenseList.module.css'

// "your share €6.17", or nothing when the logged-in user doesn't take part
function YourShare({ shares, currentUserId }) {
  const yours = shares.find((share) => share.housemate.id === currentUserId)
  if (!yours) return null

  return (
    <>
      {', '}
      <span className={styles.yourShare}>
        your share <Amount cents={yours.amountCents} />
      </span>
    </>
  )
}

function ExpenseList({ expenses, housemates, currentUserId }) {
  if (expenses.length === 0) {
    return <EmptyState title="No expenses yet">Log what you paid for the house and it shows up here.</EmptyState>
  }

  return (
    <ul>
      {expenses.map((expense) => (
        <li key={expense.id} className={styles.row}>
          <div className={styles.what}>
            <p className={styles.description}>{expense.description}</p>
            <p className={styles.details}>
              <time dateTime={expense.spentAt}>{formatDay(expense.spentAt)}</time>, split {splitLabel(expense.shares.length)}
              <YourShare shares={expense.shares} currentUserId={currentUserId} />
            </p>
          </div>
          <span className={styles.payer}>
            <Avatar name={expense.paidBy.name} color={housemateColor(expense.paidBy, housemates, currentUserId)} />
            {displayName(expense.paidBy, currentUserId)} paid
          </span>
          <CategoryChip category={expense.category} />
          <Amount cents={expense.amountCents} className={styles.amount} />
        </li>
      ))}
    </ul>
  )
}

export default ExpenseList
