// "Mon 2 Nov, 09:00": when a chore was done (a LocalDateTime string from the backend)
export function formatDateTime(dateTime) {
  const date = new Date(dateTime)
  const day = date.toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' }).replace(',', '')
  const time = date.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })
  return `${day}, ${time}`
}
