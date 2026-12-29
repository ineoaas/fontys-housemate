import { describe, expect, it } from 'vitest'
import { formatAssignmentReason } from './formatAssignmentReason.js'

describe('formatAssignmentReason', () => {
  it.each([
    ['ONLY_CANDIDATE', 3, 'Only one left in line'],
    ['FEWEST_CHORES_OVERALL', 1, 'Tied, fewest chores overall'],
    ['JOINED_EARLIEST', 0, 'Tied, joined the house first'],
    ['SWAPPED_IN', 2, 'Took over after a swap'],
  ])('formatAssignmentReason_%s_returnsSentence', (reason, timesDone, expected) => {
    expect(formatAssignmentReason(reason, timesDone)).toBe(expected)
  })

  // Boundaries around the count: never, once, more than once
  it.each([
    [0, 'Never done it yet'],
    [1, 'Fewest times done (once)'],
    [2, 'Fewest times done (2 times)'],
  ])('formatAssignmentReason_fewestOfThisChoreDone%iTimes_showsCount', (timesDone, expected) => {
    expect(formatAssignmentReason('FEWEST_OF_THIS_CHORE', timesDone)).toBe(expected)
  })

  it.each([
    [0, 'Tied, never done it yet'],
    [1, 'Tied, longest since last time'],
  ])('formatAssignmentReason_longestSinceLastDoneDone%iTimes_returnsSentence', (timesDone, expected) => {
    expect(formatAssignmentReason('LONGEST_SINCE_LAST_DONE', timesDone)).toBe(expected)
  })

  it('formatAssignmentReason_unknownReason_returnsEmptyText', () => {
    expect(formatAssignmentReason('SOMETHING_NEW', 0)).toBe('')
  })
})
