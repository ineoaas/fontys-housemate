import { describe, expect, it } from 'vitest'
import { centsLeft, customRows, customSplitErrors } from './customSplit.js'

const [JUSTIN, MIA, TOM] = ['Justin', 'Mia', 'Tom'].map((name) => ({ id: name.toLowerCase(), name }))
const rowsOf = (justin, mia) => [
  { person: JUSTIN, text: justin },
  { person: MIA, text: mia },
]

describe('customRows', () => {
  it('customRows_nothingTyped_startsWithTheEvenSplit', () => {
    const rows = customRows(1850, [JUSTIN, MIA, TOM], {})

    expect(rows.map((row) => row.text)).toEqual(['6.17', '6.17', '6.16'])
  })

  it('customRows_oneAmountTyped_keepsItAndTheEvenShareOfTheOthers', () => {
    const rows = customRows(1850, [JUSTIN, MIA], { mia: '5' })

    expect(rows.map((row) => row.text)).toEqual(['9.25', '5'])
  })

  it('customRows_fieldEmptied_staysEmpty', () => {
    expect(customRows(1850, [JUSTIN], { justin: '' })[0].text).toBe('')
  })

  it('customRows_noValidTotalOrNobody_isEmpty', () => {
    expect(customRows(null, [JUSTIN], {})).toEqual([])
    expect(customRows(1850, [], {})).toEqual([])
  })
})

describe('centsLeft', () => {
  it.each([
    ['too little', '10', '7', 150],
    ['too much', '10', '9', -50],
    ['exactly', '10', '8,50', 0],
    ['an unreadable amount', '10', 'abc', 850],
  ])('centsLeft_%s_returnsTheDifference', (_, justin, mia, expected) => {
    expect(centsLeft(1850, rowsOf(justin, mia))).toBe(expected)
  })
})

describe('customSplitErrors', () => {
  it('customSplitErrors_addsUp_returnsNull', () => {
    expect(customSplitErrors(1850, rowsOf('10', '8.50'), JUSTIN.id)).toBeNull()
  })

  it('customSplitErrors_noRows_leavesItToTheOtherErrors', () => {
    expect(customSplitErrors(null, [], JUSTIN.id)).toBeNull()
  })

  // One cent on both sides of the total
  it.each([
    ['8.49', 'Divide the €0.01 that is left, so the shares add up to €18.50.'],
    ['8.51', 'Take off €0.01, so the shares add up to €18.50.'],
  ])('customSplitErrors_miaPays %s_saysHowToFixTheTotal', (mia, expected) => {
    expect(customSplitErrors(1850, rowsOf('10', mia), JUSTIN.id)).toEqual({ people: {}, total: expected })
  })

  it.each([
    ['empty', ''],
    ['zero', '0'],
    ['zero with decimals', '0,00'],
  ])('customSplitErrors_%s_saysToLeaveThatPersonOut', (_, mia) => {
    expect(customSplitErrors(1850, rowsOf('18.50', mia), JUSTIN.id)).toEqual({
      people: { mia: 'Type at least 0.01, or leave Mia out of the split.' },
    })
  })

  it('customSplitErrors_ownFieldEmpty_saysYourself', () => {
    expect(customSplitErrors(1850, rowsOf('', '18.50'), JUSTIN.id).people.justin).toBe(
      'Type at least 0.01, or leave yourself out of the split.',
    )
  })

  it('customSplitErrors_notAnAmount_saysHowToTypeIt', () => {
    expect(customSplitErrors(1850, rowsOf('10', '8,5O'), JUSTIN.id).people.mia).toBe(
      '"8,5O" is not an amount. Use digits only, like 18.50.',
    )
  })
})
