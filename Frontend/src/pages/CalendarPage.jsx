import { useState } from 'react'
import Button from '../components/common/Button.jsx'
import Card from '../components/common/Card.jsx'
import EmptyState from '../components/common/EmptyState.jsx'
import PageHeader from '../components/layout/PageHeader.jsx'
import ChoreCalendar from '../features/calendar/components/ChoreCalendar.jsx'
import { useChoreHistory } from '../features/chores/hooks/useChoreHistory.js'
import { useChoreUpdates } from '../features/chores/hooks/useChoreUpdates.js'
import { useChores } from '../features/chores/hooks/useChores.js'
import { useHousemates } from '../features/housemates/hooks/useHousemates.js'
import styles from './CalendarPage.module.css'

const NO_FILTERS = {}

// today can be passed in by tests; otherwise the date is read once when the page opens
function CalendarPage({ user, today: initialToday }) {
  const [today] = useState(() => initialToday ?? new Date())
  const [month, setMonth] = useState(() => new Date(today.getFullYear(), today.getMonth(), 1))
  // Bumping this makes the chores and history load again
  const [reloadKey, setReloadKey] = useState(0)
  const reload = () => setReloadKey((key) => key + 1)
  const { chores, error } = useChores(user.houseId, reloadKey)
  const { completions, error: historyError } = useChoreHistory(user.houseId, NO_FILTERS, reloadKey)
  const { housemates } = useHousemates(user.houseId)
  // Reload when a housemate changes a chore
  useChoreUpdates(user.houseId, reload)

  const showMonth = (offset) => setMonth((shown) => new Date(shown.getFullYear(), shown.getMonth() + offset, 1))
  const title = month.toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })
  const houseIsNew = completions !== null && completions.length === 0 && chores.length === 0

  return (
    <>
      <PageHeader eyebrow="Calendar" title={title}>
        <Button variant="secondary" size="small" onClick={() => showMonth(-1)}>
          Previous month
        </Button>
        <Button variant="secondary" size="small" onClick={() => setMonth(new Date(today.getFullYear(), today.getMonth(), 1))}>
          Today
        </Button>
        <Button variant="secondary" size="small" onClick={() => showMonth(1)}>
          Next month
        </Button>
      </PageHeader>

      <Card className={styles.calendarCard}>
        {error && <p className="error">{error}</p>}
        {historyError && <p className="error">{historyError}</p>}
        {houseIsNew ? (
          <EmptyState title="No chores yet">Add a chore on the Chores page and its due dates show up here.</EmptyState>
        ) : (
          <>
            <ul className={styles.legend} aria-label="What the colours mean">
              <li className={`${styles.key} ${styles.done}`}>Done</li>
              <li className={`${styles.key} ${styles.due}`}>Due now</li>
              <li className={`${styles.key} ${styles.mine}`}>Your turn</li>
              <li className={`${styles.key} ${styles.upcoming}`}>Coming up, nobody picked yet</li>
            </ul>
            <ChoreCalendar
              month={month}
              today={today}
              chores={chores}
              completions={completions ?? []}
              housemates={housemates}
              currentUserId={user.id}
            />
          </>
        )}
      </Card>
    </>
  )
}

export default CalendarPage
