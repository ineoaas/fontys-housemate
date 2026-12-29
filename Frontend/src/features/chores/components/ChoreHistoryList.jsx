import Avatar from '../../../components/common/Avatar.jsx'
import EmptyState from '../../../components/common/EmptyState.jsx'
import { formatDateTime } from '../../../utils/formatDateTime.js'
import { housemateColor } from '../../../utils/personColor.js'
import styles from './ChoreHistoryList.module.css'

// Completed chores, newest first. filtered changes the empty text, because then the house may well have history.
function ChoreHistoryList({ completions, housemates = [], currentUserId, filtered = false }) {
  const colorOf = (person) => housemateColor(person, housemates, currentUserId)

  if (completions.length === 0) {
    return filtered ? (
      <EmptyState title="No completed chores match these filters">Try another housemate or chore.</EmptyState>
    ) : (
      <EmptyState title="No completed chores yet">When someone marks a chore as done, it shows up here.</EmptyState>
    )
  }

  return (
    <table className={styles.table}>
      <caption className={styles.visuallyHidden}>Completed chores, newest first</caption>
      <thead>
        <tr>
          <th scope="col">Chore</th>
          <th scope="col">Done by</th>
          <th scope="col" className={styles.when}>
            When
          </th>
        </tr>
      </thead>
      <tbody>
        {completions.map((completion) => (
          <tr key={completion.id}>
            <th scope="row" className={styles.name}>
              <span className={styles.choreName}>{completion.choreName}</span>
            </th>
            <td>
              <span className={styles.person}>
                <Avatar name={completion.doneBy.name} color={colorOf(completion.doneBy)} />
                <span className={styles.personText}>
                  <span className={styles.personName}>{completion.doneBy.name}</span>
                  {/* Someone else's turn: said neutrally, it is a favour and not a fault */}
                  {completion.assignedTo && completion.assignedTo.id !== completion.doneBy.id && (
                    <span className={styles.pill}>Covered for {completion.assignedTo.name}</span>
                  )}
                </span>
              </span>
            </td>
            <td className={styles.when}>
              <time dateTime={completion.completedAt}>{formatDateTime(completion.completedAt)}</time>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default ChoreHistoryList
