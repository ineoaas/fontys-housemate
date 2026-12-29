import { describe, expect, it } from 'vitest'
import { splitEvenly, unevenSplitNote } from './splitEvenly.js'

const [JUSTIN, MIA, TOM, SAM] = ['Justin', 'Mia', 'Tom', 'Sam'].map((name) => ({ id: name.toLowerCase(), name }))

const people = (count) => Array.from({ length: count }, (_, i) => ({ id: `u${i}`, name: `User ${i}` }))

describe('splitEvenly', () => {
  // The same table as ShareAllocatorTests in the backend
  it.each([
    [1850, 3, [617, 617, 616]],
    [10000, 3, [3334, 3333, 3333]],
    [5, 3, [2, 2, 1]],
    [1000, 7, [143, 143, 143, 143, 143, 143, 142]],
    [2, 3, [1, 1, 0]],
    [999, 1, [999]],
  ])('splitEvenly_%i cents over %i people_gives %j', (amountCents, count, expected) => {
    const shares = splitEvenly(amountCents, people(count))

    expect(shares.map((share) => share.amountCents)).toEqual(expected)
    expect(shares.map((share) => share.person)).toEqual(people(count))
  })
})

describe('unevenSplitNote', () => {
  it.each([
    ['one person pays less', 1850, [JUSTIN, MIA, TOM], { who: 'Tom pays', amountCents: 616, each: false }],
    ['one person pays more', 10000, [TOM, MIA, JUSTIN], { who: 'Tom pays', amountCents: 3334, each: false }],
    ['logged-in user pays more', 10000, [JUSTIN, MIA, TOM], { who: 'You pay', amountCents: 3334, each: false }],
    ['as many pay more as less', 890, [JUSTIN, MIA, TOM, SAM], { who: 'You and Mia pay', amountCents: 223, each: true }],
    ['everyone pays the same', 900, [JUSTIN, MIA, TOM], null],
    ['one person', 999, [JUSTIN], null],
  ])('unevenSplitNote_%s_namesTheSmallerGroup', (_, amountCents, participants, expected) => {
    expect(unevenSplitNote(splitEvenly(amountCents, participants), JUSTIN.id)).toEqual(expected)
  })
})
