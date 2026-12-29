import { get, houseUrl, post, uuidSegment } from '../../../services/api.js'

function choreUrl(houseId, choreId, path) {
  return houseUrl(houseId, `chores/${uuidSegment(choreId, 'chore')}/${path}`)
}

export function getChores(houseId) {
  return get(houseUrl(houseId, 'chores'))
}

export function createChore(houseId, name, intervalDays, effort) {
  return post(houseUrl(houseId, 'chores'), { name, intervalDays, effort })
}

// Completed chores, newest first: [{ id, choreId, choreName, completedAt, assignedTo, doneBy }].
// Both filters are optional; each id is checked by uuidSegment before it goes in the query string.
export function getChoreHistory(houseId, { choreId, doneById } = {}) {
  const query = new URLSearchParams()
  if (choreId) query.set('choreId', uuidSegment(choreId, 'chore'))
  if (doneById) query.set('doneById', uuidSegment(doneById, 'housemate'))
  const search = query.toString()
  return get(houseUrl(houseId, search ? `chore-completions?${search}` : 'chore-completions'))
}

// The chore's current period: { assignee: { id, name }, reason, assigneeTimesDone, periodStart, dueAt,
// status: 'OPEN' | 'DONE', previousPeriodMissed }.
// async, so an invalid chore id becomes a rejected promise (one "Unknown" row) instead of a throw that stops the whole list
export async function getTurn(houseId, choreId) {
  return get(choreUrl(houseId, choreId, 'turn'))
}

// doneById is the assignee, or a housemate who covered for them (they get the credit)
export async function completeChore(houseId, choreId, doneById) {
  return post(choreUrl(houseId, choreId, 'completions'), { doneById })
}

// The assignee can't do it this period; resolves to the housemate who gets it instead
export async function requestSwap(houseId, choreId, requestedById) {
  return post(choreUrl(houseId, choreId, 'swaps'), { requestedById })
}
