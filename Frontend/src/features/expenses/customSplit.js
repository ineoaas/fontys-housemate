import { displayName } from '../../utils/displayName.js'
import { amountError, formatCents, parseAmountToCents } from '../../utils/money.js'
import { splitEvenly } from './splitEvenly.js'

// One row per participant with the text in their field.
// A field shows the even share until the user types in it, so only what differs has to change.
export function customRows(amountCents, participants, typedAmounts) {
  if (amountCents === null || participants.length === 0) return []

  return splitEvenly(amountCents, participants).map(({ person, amountCents: evenShare }) => ({
    person,
    text: typedAmounts[person.id] ?? formatCents(evenShare).slice(1),
  }))
}

// Above zero: still to divide. Below zero: too much. An amount that can't be read counts as nothing.
export function centsLeft(amountCents, rows) {
  return rows.reduce((left, row) => left - (parseAmountToCents(row.text) ?? 0), amountCents)
}

// { people: { [id]: message }, total: message }, or null when the custom split is fine
export function customSplitErrors(amountCents, rows, currentUserId) {
  // No rows means the total or the people are missing, and those have their own errors
  if (rows.length === 0) return null

  const people = {}
  for (const { person, text } of rows) {
    const message = shareError(person, text, currentUserId)
    if (message) people[person.id] = message
  }
  if (Object.keys(people).length > 0) return { people }

  const left = centsLeft(amountCents, rows)
  if (left === 0) return null
  const fix = left > 0 ? `Divide the ${formatCents(left)} that is left` : `Take off ${formatCents(-left)}`
  return { people, total: `${fix}, so the shares add up to ${formatCents(amountCents)}.` }
}

function shareError(person, text, currentUserId) {
  // Number('') is 0 too, so this covers an empty field
  if (Number(text.replace(',', '.')) === 0) {
    const name = displayName(person, currentUserId)
    return `Type at least 0.01, or leave ${name === 'You' ? 'yourself' : name} out of the split.`
  }
  return amountError(text)
}
