// "MONDAY 9 NOVEMBER", the eyebrow above the dashboard title
export function formatLongDate(date) {
  return date.toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' }).replace(',', '').toUpperCase()
}

// ISO 8601 week number ("WEEK 46"): weeks start on Monday, week 1 holds the first Thursday of the year
export function isoWeek(date) {
  const day = new Date(Date.UTC(date.getFullYear(), date.getMonth(), date.getDate()))
  const weekday = day.getUTCDay() || 7
  day.setUTCDate(day.getUTCDate() + 4 - weekday)
  const yearStart = new Date(Date.UTC(day.getUTCFullYear(), 0, 1))
  return Math.ceil(((day - yearStart) / 86400000 + 1) / 7)
}

// "Wed 25 Nov" (a LocalDateTime string from the backend)
export function formatDay(dateTime) {
  return new Date(dateTime).toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' }).replace(',', '')
}

// "Due Tue 15 Dec": a chore has to be done before dueAt
export function formatDue(dueAt) {
  return `Due ${formatDay(dueAt)}`
}
