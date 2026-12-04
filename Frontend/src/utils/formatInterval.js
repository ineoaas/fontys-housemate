// How often a chore repeats: "Every day", "Every 3 days", "Every week"
export function formatInterval(intervalDays) {
  if (intervalDays === 1) return 'Every day'
  if (intervalDays === 7) return 'Every week'
  return `Every ${intervalDays} days`
}
