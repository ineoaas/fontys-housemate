// One row for every other person, seen from the logged-in user: [{ person, cents }].
// cents above zero: they owe you. Below zero: you owe them. Zero: you are square.
export function myBalances(debts, housemates, currentUserId) {
  const open = debts
    .filter((debt) => debt.from.id === currentUserId || debt.to.id === currentUserId)
    .map((debt) =>
      debt.to.id === currentUserId
        ? { person: debt.from, cents: debt.amountCents }
        : { person: debt.to, cents: -debt.amountCents },
    )
  const square = housemates
    .filter((housemate) => housemate.id !== currentUserId)
    .filter((housemate) => !open.some((row) => row.person.id === housemate.id))
    .map((housemate) => ({ person: housemate, cents: 0 }))

  // Open debts first; they come from the expenses, so someone who moved out is still in here
  return [...open, ...square]
}

// Above zero you get money back, below zero you owe
export function myTotal(rows) {
  return rows.reduce((total, row) => total + row.cents, 0)
}
