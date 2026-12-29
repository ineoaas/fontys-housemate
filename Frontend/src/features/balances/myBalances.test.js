import { describe, expect, it } from 'vitest'
import { myBalances, myTotal } from './myBalances.js'

const [JUSTIN, MIA, TOM, SAM, OLGA] = ['Justin', 'Mia', 'Tom', 'Sam', 'Olga'].map((name) => ({ id: name.toLowerCase(), name }))
const HOUSEMATES = [JUSTIN, MIA, TOM, SAM]

// The worked example from the user story, as the backend returns it
const DEBTS = [
  { from: MIA, to: JUSTIN, amountCents: 788 },
  { from: JUSTIN, to: TOM, amountCents: 60 },
  { from: SAM, to: JUSTIN, amountCents: 1587 },
  { from: MIA, to: TOM, amountCents: 849 },
  { from: MIA, to: SAM, amountCents: 1498 },
  { from: SAM, to: TOM, amountCents: 268 },
]

describe('myBalances', () => {
  it('myBalances_exampleDebts_showsOnlyDebtsWithTheLoggedInUser', () => {
    expect(myBalances(DEBTS, HOUSEMATES, JUSTIN.id)).toEqual([
      { person: MIA, cents: 788 },
      { person: TOM, cents: -60 },
      { person: SAM, cents: 1587 },
    ])
  })

  it('myBalances_squareWithSomeone_putsThemAfterTheOpenDebts', () => {
    const rows = myBalances([{ from: SAM, to: JUSTIN, amountCents: 100 }], HOUSEMATES, JUSTIN.id)

    expect(rows.map((row) => row.person.name)).toEqual(['Sam', 'Mia', 'Tom'])
    expect(rows.map((row) => row.cents)).toEqual([100, 0, 0])
  })

  it('myBalances_personNoLongerInTheHouse_keepsTheirDebt', () => {
    const rows = myBalances([{ from: OLGA, to: JUSTIN, amountCents: 500 }], [JUSTIN], JUSTIN.id)

    expect(rows).toEqual([{ person: OLGA, cents: 500 }])
  })
})

describe('myTotal', () => {
  it.each([
    ['Justin', JUSTIN, 2315],
    ['Mia', MIA, -3135],
    ['Tom', TOM, 1177],
    ['Sam', SAM, -357],
  ])('myTotal_%s in the example_matchesTheUserStory', (_, person, expected) => {
    expect(myTotal(myBalances(DEBTS, HOUSEMATES, person.id))).toBe(expected)
  })
})
