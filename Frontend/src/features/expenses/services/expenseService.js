import { get, houseUrl, post } from '../../../services/api.js'

// Newest first: [{ id, description, amountCents, category, spentAt, paidBy: { id, name },
// shares: [{ housemate: { id, name }, amountCents }] }]
export function getExpenses(houseId) {
  return get(houseUrl(houseId, 'expenses'))
}

// expense: { description, amountCents, category, paidById } plus how to split it:
// participantIds for an even split, or customShares: [{ housemateId, amountCents }]
export async function createExpense(houseId, expense) {
  return post(houseUrl(houseId, 'expenses'), expense)
}
