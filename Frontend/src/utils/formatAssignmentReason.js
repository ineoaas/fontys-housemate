function times(count) {
  return count === 1 ? 'once' : `${count} times`
}

// Why a housemate has a chore, from the backend's reason code. Shown under their name, so people can see
// the split follows a rule. Every reason after the first is a tie-break between people who did it equally often.
export function formatAssignmentReason(reason, timesDone) {
  switch (reason) {
    case 'ONLY_CANDIDATE':
      return 'Only one left in line'
    case 'FEWEST_OF_THIS_CHORE':
      return timesDone === 0 ? 'Never done it yet' : `Fewest times done (${times(timesDone)})`
    case 'FEWEST_CHORES_OVERALL':
      return 'Tied, fewest chores overall'
    case 'LONGEST_SINCE_LAST_DONE':
      return timesDone === 0 ? 'Tied, never done it yet' : 'Tied, longest since last time'
    case 'JOINED_EARLIEST':
      return 'Tied, joined the house first'
    case 'SWAPPED_IN':
      return 'Took over after a swap'
    default:
      return ''
  }
}
