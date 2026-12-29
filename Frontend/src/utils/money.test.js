import { describe, expect, it } from 'vitest'
import { amountError, formatCents, parseAmountToCents } from './money.js'

describe('parseAmountToCents', () => {
  it.each([
    ['18', 1800],
    ['18.5', 1850],
    ['18.50', 1850],
    ['18,50', 1850],
    [' 18.50 ', 1850],
    ['0.01', 1],
    // These go wrong when a decimal is multiplied by 100
    ['1.15', 115],
    ['8.29', 829],
    ['100000', 10_000_000],
  ])('parseAmountToCents_validText %s_returns %i cents', (text, expected) => {
    expect(parseAmountToCents(text)).toBe(expected)
  })

  it.each([
    ['empty', ''],
    ['spaces', '   '],
    ['zero', '0'],
    ['zero with decimals', '0.00'],
    ['negative', '-5'],
    ['letters', 'abc'],
    ['a letter O instead of a zero', '18,5O'],
    ['more than 2 decimals', '18.505'],
    ['no decimals after the point', '18.'],
    ['two separators', '1.000,50'],
    ['one cent above the maximum', '100000.01'],
  ])('parseAmountToCents_%s_returnsNull', (_, text) => {
    expect(parseAmountToCents(text)).toBeNull()
  })
})

describe('amountError', () => {
  it.each([
    ['', 'Type an amount, like 18.50.'],
    ['18,5O', '"18,5O" is not an amount. Use digits only, like 18.50.'],
    ['0', 'Use an amount from €0.01 up to €100000.00.'],
    ['100000.01', 'Use an amount from €0.01 up to €100000.00.'],
    ['18.50', null],
  ])('amountError_typed "%s"_returns %s', (text, expected) => {
    expect(amountError(text)).toBe(expected)
  })
})

describe('formatCents', () => {
  it.each([
    [1850, '€18.50'],
    [1805, '€18.05'],
    [100, '€1.00'],
    [5, '€0.05'],
    [0, '€0.00'],
    [10_000_000, '€100000.00'],
  ])('formatCents_%i_returns %s', (amountCents, expected) => {
    expect(formatCents(amountCents)).toBe(expected)
  })
})
