import Avatar from '../../../components/common/Avatar'
import EffortDots from '../../../components/common/EffortDots'
import { formatInterval } from '../../../utils/formatInterval.js'
import { personColor } from '../../../utils/personColor.js'
import styles from './ChoreTable.module.css'

// housemates is only used to give each person the same avatar colour as on the dashboard
function ChoreTable({ chores, housemates = [], currentUserId }) {
  function colorOf(person) {
    const index = housemates.findIndex((housemate) => housemate.id === person.id)
    return personColor(person.id, currentUserId, Math.max(index, 0))
  }

  return (
    <table className={styles.table}>
      <thead>
        <tr>
          <th scope="col">Chore</th>
          <th scope="col" className={styles.assignee}>
            Next up
          </th>
          <th scope="col" className={styles.repeats}>
            Repeats
          </th>
          <th scope="col" className={styles.effort}>
            Effort
          </th>
        </tr>
      </thead>
      <tbody>
        {chores.length === 0 && (
          <tr>
            <td colSpan={4} className={styles.empty}>
              No chores yet. Add the first one with the button above.
            </td>
          </tr>
        )}
        {chores.map((chore) => (
          <tr key={chore.id}>
            <th scope="row" className={styles.name}>
              {chore.name}
            </th>
            <td className={styles.assignee}>
              {chore.assignee ? (
                <span className={styles.person}>
                  <Avatar name={chore.assignee.name} color={colorOf(chore.assignee)} />
                  <span className={styles.personName}>
                    {chore.assignee.id === currentUserId ? 'You' : chore.assignee.name}
                  </span>
                </span>
              ) : (
                <span className={styles.unknown}>Unknown</span>
              )}
            </td>
            <td className={styles.repeats}>{formatInterval(chore.intervalDays)}</td>
            <td className={styles.effort}>
              <EffortDots effort={chore.effort} />
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

export default ChoreTable
