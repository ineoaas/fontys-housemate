import Avatar from '../../../components/common/Avatar.jsx'
import { housemateColor } from '../../../utils/personColor.js'
import { dayKey, entriesByDay, monthDays, weekdayIndex } from '../calendarDays.js'
import styles from './ChoreCalendar.module.css'

const WEEKDAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

// One month of chores: what was done, what is due now, and later due dates.
// A grid of days on wide screens, a list of the days that have something on phones.
function ChoreCalendar({ month, today, chores, completions, housemates = [], currentUserId }) {
  const days = monthDays(month)
  const entries = entriesByDay(chores, completions, month)
  const todayKey = dayKey(today)
  const nameOf = (person) => (person.id === currentUserId ? 'you' : person.name)

  // Plain words for each entry; covering is a favour, so it's said without blame
  function detailOf(entry) {
    if (entry.kind === 'done') {
      return entry.coveredFor ? `Done by ${nameOf(entry.person)}, covered for ${nameOf(entry.coveredFor)}` : `Done by ${nameOf(entry.person)}`
    }
    if (entry.kind === 'due') {
      return entry.person.id === currentUserId ? 'Your turn' : `${entry.person.name}'s turn`
    }
    return 'Nobody picked yet'
  }

  return (
    <div className={styles.calendar}>
      {/* Each day says its own weekday for screen readers, so these headings are only visual */}
      <div className={styles.weekdays} aria-hidden="true">
        {WEEKDAYS.map((weekday) => (
          <span key={weekday}>{weekday}</span>
        ))}
      </div>
      <ol className={styles.days}>
        {days.map((day, index) => {
          const key = dayKey(day)
          const dayEntries = entries[key] ?? []
          const isToday = key === todayKey
          return (
            <li
              key={key}
              className={`${styles.day} ${dayEntries.length === 0 ? styles.empty : ''} ${isToday ? styles.today : ''}`}
              style={index === 0 ? { gridColumnStart: weekdayIndex(day) + 1 } : undefined}
              aria-current={isToday ? 'date' : undefined}
            >
              <time dateTime={key} className={styles.date}>
                <span className={styles.dayNumber} aria-hidden="true">
                  {day.getDate()}
                </span>
                <span className={styles.dayLabel}>
                  {day.toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' }).replace(',', '')}
                  {isToday && ', today'}
                </span>
              </time>
              {dayEntries.length > 0 && (
                <ul className={styles.entries}>
                  {dayEntries.map((entry) => (
                    <li
                      key={entry.key}
                      className={`${styles.entry} ${styles[entry.kind]} ${entry.kind === 'due' && entry.person.id === currentUserId ? styles.mine : ''}`}
                    >
                      {entry.person && (
                        <Avatar name={entry.person.name} color={housemateColor(entry.person, housemates, currentUserId)} size={20} />
                      )}
                      <span className={styles.entryText}>
                        <span className={styles.choreName}>{entry.choreName}</span>
                        <span className={styles.detail}>{detailOf(entry)}</span>
                      </span>
                    </li>
                  ))}
                </ul>
              )}
            </li>
          )
        })}
      </ol>
      {Object.keys(entries).length === 0 && <p className={styles.nothing}>Nothing on the calendar this month.</p>}
    </div>
  )
}

export default ChoreCalendar
