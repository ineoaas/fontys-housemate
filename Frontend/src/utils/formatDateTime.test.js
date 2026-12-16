import { describe, expect, it } from 'vitest'
import { formatDateTime } from './formatDateTime.js'

describe('formatDateTime', () => {
  it('formatDateTime_morning_showsShortDayDateAndTwoDigitTime', () => {
    const completedAt = '2026-11-02T09:00:00'

    const text = formatDateTime(completedAt)

    expect(text).toBe('Mon 2 Nov, 09:00')
  })

  it('formatDateTime_evening_uses24HourClock', () => {
    const completedAt = '2026-12-15T21:35:12.123456'

    const text = formatDateTime(completedAt)

    expect(text).toBe('Tue 15 Dec, 21:35')
  })
})
