// Date helpers for the chore calendar. All dates are local, like the LocalDateTime strings the backend sends.

// "2026-12-14": the key of a day in the calendar
export function dayKey(date) {
  const pad = (number) => String(number).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

// Every day of the month that date falls in, as local midnights
export function monthDays(date) {
  const year = date.getFullYear()
  const month = date.getMonth()
  const length = new Date(year, month + 1, 0).getDate()
  return Array.from({ length }, (_, index) => new Date(year, month, index + 1))
}

// Column of a date in a week that starts on Monday: 0 for Monday, 6 for Sunday
export function weekdayIndex(date) {
  return (date.getDay() + 6) % 7
}

// Same time of day, days later; by calendar day, so a clock change doesn't shift the time
function addDays(date, days) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate() + days, date.getHours(), date.getMinutes())
}

// What happens on each day of the month: { '2026-12-14': [entry, ...] }, each day sorted by time.
// entry.kind is 'done' (a completion), 'due' (the current period, with its assignee) or
// 'upcoming' (a later period: the rotation only picks someone when it starts, so it has no person).
export function entriesByDay(chores, completions, date) {
  const first = new Date(date.getFullYear(), date.getMonth(), 1)
  const next = new Date(date.getFullYear(), date.getMonth() + 1, 1)
  const days = {}

  function add(at, entry) {
    if (at >= first && at < next) {
      days[dayKey(at)] ??= []
      days[dayKey(at)].push({ ...entry, at })
    }
  }

  for (const completion of completions) {
    const covered = completion.assignedTo && completion.assignedTo.id !== completion.doneBy.id
    add(new Date(completion.completedAt), {
      kind: 'done',
      key: completion.id,
      choreName: completion.choreName,
      person: completion.doneBy,
      coveredFor: covered ? completion.assignedTo : null,
    })
  }

  for (const chore of chores) {
    // Without its turn (the lookup failed) the due dates are unknown
    if (!chore.turn) continue
    const dueAt = new Date(chore.turn.dueAt)
    // A done period already shows as its completion
    if (chore.turn.status === 'OPEN') {
      add(dueAt, { kind: 'due', key: `${chore.id}-due`, choreName: chore.name, person: chore.turn.assignee })
    }
    // Periods run back to back, so each later one is due intervalDays after the one before
    for (let due = addDays(dueAt, chore.intervalDays); due < next; due = addDays(due, chore.intervalDays)) {
      add(due, { kind: 'upcoming', key: `${chore.id}-${dayKey(due)}`, choreName: chore.name, person: null })
    }
  }

  for (const entries of Object.values(days)) {
    entries.sort((a, b) => a.at - b.at)
  }
  return days
}
