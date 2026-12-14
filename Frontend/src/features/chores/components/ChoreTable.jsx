import Avatar from '../../../components/common/Avatar.jsx'
import Button from '../../../components/common/Button.jsx'
import EffortDots from '../../../components/common/EffortDots.jsx'
import { formatAssignmentReason } from '../../../utils/formatAssignmentReason.js'
import { formatDue } from '../../../utils/formatDate.js'
import { formatInterval } from '../../../utils/formatInterval.js'
import { personColor } from '../../../utils/personColor.js'
import styles from './ChoreTable.module.css'

// housemates is only used to give each person the same avatar colour as on the dashboard.
// onMarkDone is used both by the assignee and by a housemate covering for them; onSwap only by the assignee.
function ChoreTable({ chores, housemates = [], currentUserId, onMarkDone, onSwap, busyChoreId = null }) {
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
            Assigned to
          </th>
          <th scope="col" className={styles.repeats}>
            Repeats
          </th>
          <th scope="col" className={styles.effort}>
            Effort
          </th>
          <th scope="col" className={styles.actions}>
            <span className={styles.visuallyHidden}>Actions</span>
          </th>
        </tr>
      </thead>
      <tbody>
        {chores.length === 0 && (
          <tr>
            <td colSpan={5} className={styles.empty}>
              No chores yet. Add the first one with the button above.
            </td>
          </tr>
        )}
        {chores.map((chore) => (
          <tr key={chore.id}>
            <th scope="row" className={styles.name}>
              <span className={styles.choreName}>{chore.name}</span>
              {chore.turn && <TurnStatus turn={chore.turn} />}
            </th>
            <td className={styles.assignee}>
              {chore.turn ? (
                <span className={styles.person}>
                  <Avatar name={chore.turn.assignee.name} color={colorOf(chore.turn.assignee)} />
                  <span className={styles.personText}>
                    <span className={styles.personName}>
                      {chore.turn.assignee.id === currentUserId ? 'You' : chore.turn.assignee.name}
                    </span>
                    <span className={styles.reason}>
                      {formatAssignmentReason(chore.turn.reason, chore.turn.assigneeTimesDone)}
                    </span>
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
            <td className={styles.actions}>
              {chore.turn?.status === 'OPEN' && (
                <TurnActions
                  chore={chore}
                  isAssignee={chore.turn.assignee.id === currentUserId}
                  busy={busyChoreId === chore.id}
                  onMarkDone={onMarkDone}
                  onSwap={onSwap}
                />
              )}
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

function TurnStatus({ turn }) {
  return (
    <span className={styles.pills}>
      {turn.status === 'DONE' ? (
        <span className={`${styles.pill} ${styles.done}`}>Done</span>
      ) : (
        <span className={styles.pill}>{formatDue(turn.dueAt)}</span>
      )}
      {turn.previousPeriodMissed && <span className={`${styles.pill} ${styles.missed}`}>Missed last time</span>}
    </span>
  )
}

// The assignee can mark it done or pass it on; anyone else can do it for them and get the credit
function TurnActions({ chore, isAssignee, busy, onMarkDone, onSwap }) {
  if (!isAssignee) {
    return (
      <Button variant="secondary" size="small" disabled={busy} onClick={() => onMarkDone(chore)}>
        I did it
      </Button>
    )
  }
  return (
    <span className={styles.buttons}>
      <Button size="small" disabled={busy} onClick={() => onMarkDone(chore)}>
        Mark done
      </Button>
      <Button variant="secondary" size="small" disabled={busy} onClick={() => onSwap(chore)}>
        Can&apos;t do it
      </Button>
    </span>
  )
}

export default ChoreTable
