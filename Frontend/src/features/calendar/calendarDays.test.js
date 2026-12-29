import { describe, expect, it } from 'vitest'
import { dayKey, entriesByDay, monthDays, weekdayIndex } from './calendarDays.js'

const DECEMBER = new Date(2026, 11, 1)
const TOM = { id: 'u2', name: 'Tom' }
const LISA = { id: 'u3', name: 'Lisa' }

// A chore as useChores returns it: the chore plus its current turn
function choreWithTurn(changes = {}, turnChanges = {}) {
  return {
    id: 'c1',
    name: 'dishes',
    intervalDays: 7,
    effort: 2,
    turn: { assignee: TOM, status: 'OPEN', dueAt: '2026-12-14T10:00:00', ...turnChanges },
    ...changes,
  }
}

describe('monthDays', () => {
  it('monthDays_december_returnsAll31DaysFromThe1st', () => {
    const days = monthDays(new Date(2026, 11, 15))

    expect(days).toHaveLength(31)
    expect(dayKey(days[0])).toBe('2026-12-01')
    expect(dayKey(days[30])).toBe('2026-12-31')
  })

  it('monthDays_februaryInLeapYear_returns29Days', () => {
    const days = monthDays(new Date(2028, 1, 1))

    expect(days).toHaveLength(29)
  })
})

describe('weekdayIndex', () => {
  it('weekdayIndex_mondayAndSunday_returnFirstAndLastColumn', () => {
    const monday = new Date(2026, 11, 14)
    const sunday = new Date(2026, 11, 20)

    expect(weekdayIndex(monday)).toBe(0)
    expect(weekdayIndex(sunday)).toBe(6)
  })
})

describe('entriesByDay', () => {
  it('entriesByDay_completion_isDoneOnItsDayWithWhoDidIt', () => {
    const completions = [{ id: 'x1', choreName: 'dishes', completedAt: '2026-12-03T19:30:00', assignedTo: TOM, doneBy: TOM }]

    const days = entriesByDay([], completions, DECEMBER)

    expect(days['2026-12-03']).toEqual([expect.objectContaining({ kind: 'done', choreName: 'dishes', person: TOM, coveredFor: null })])
  })

  it('entriesByDay_doneByDiffersFromAssignee_marksWhoWasCoveredFor', () => {
    const completions = [{ id: 'x1', choreName: 'dishes', completedAt: '2026-12-03T19:30:00', assignedTo: TOM, doneBy: LISA }]

    const days = entriesByDay([], completions, DECEMBER)

    expect(days['2026-12-03'][0]).toEqual(expect.objectContaining({ person: LISA, coveredFor: TOM }))
  })

  it('entriesByDay_completionWithoutAssignee_isNotCovered', () => {
    const completions = [{ id: 'x1', choreName: 'dishes', completedAt: '2026-12-03T19:30:00', assignedTo: null, doneBy: LISA }]

    const days = entriesByDay([], completions, DECEMBER)

    expect(days['2026-12-03'][0].coveredFor).toBeNull()
  })

  it('entriesByDay_openTurn_isDueOnDueAtDayWithAssignee', () => {
    const chores = [choreWithTurn()]

    const days = entriesByDay(chores, [], DECEMBER)

    expect(days['2026-12-14']).toEqual([expect.objectContaining({ kind: 'due', choreName: 'dishes', person: TOM })])
  })

  it('entriesByDay_doneTurn_hasNoDueEntry', () => {
    const chores = [choreWithTurn({}, { status: 'DONE' })]

    const days = entriesByDay(chores, [], DECEMBER)

    expect(days['2026-12-14']).toBeUndefined()
  })

  it('entriesByDay_laterPeriods_upcomingEveryIntervalWithoutPersonUntilMonthEnd', () => {
    const chores = [choreWithTurn()]

    const days = entriesByDay(chores, [], DECEMBER)

    expect(days['2026-12-21']).toEqual([expect.objectContaining({ kind: 'upcoming', person: null })])
    expect(days['2026-12-28']).toEqual([expect.objectContaining({ kind: 'upcoming' })])
    expect(Object.keys(days)).toEqual(['2026-12-14', '2026-12-21', '2026-12-28'])
  })

  it('entriesByDay_nextMonth_showsOnlyUpcomingThatFallInIt', () => {
    const chores = [choreWithTurn()]

    const days = entriesByDay(chores, [], new Date(2027, 0, 1))

    expect(Object.keys(days)).toEqual(['2027-01-04', '2027-01-11', '2027-01-18', '2027-01-25'])
  })

  it('entriesByDay_earlierMonth_showsNoDueOrUpcoming', () => {
    const chores = [choreWithTurn()]

    const days = entriesByDay(chores, [], new Date(2026, 10, 1))

    expect(days).toEqual({})
  })

  it('entriesByDay_turnLookupFailed_showsNoDueDates', () => {
    const chores = [choreWithTurn({ turn: null })]

    const days = entriesByDay(chores, [], DECEMBER)

    expect(days).toEqual({})
  })

  it('entriesByDay_completionInOtherMonth_isLeftOut', () => {
    const completions = [{ id: 'x1', choreName: 'dishes', completedAt: '2026-11-30T23:59:00', assignedTo: TOM, doneBy: TOM }]

    const days = entriesByDay([], completions, DECEMBER)

    expect(days).toEqual({})
  })

  it('entriesByDay_severalOnOneDay_sortedByTime', () => {
    const completions = [
      { id: 'late', choreName: 'trash', completedAt: '2026-12-14T20:00:00', assignedTo: TOM, doneBy: TOM },
      { id: 'early', choreName: 'vacuum', completedAt: '2026-12-14T08:00:00', assignedTo: TOM, doneBy: TOM },
    ]

    const days = entriesByDay([choreWithTurn()], completions, DECEMBER)

    expect(days['2026-12-14'].map((entry) => entry.choreName)).toEqual(['vacuum', 'dishes', 'trash'])
  })
})
