import { get, houseUrl, post, uuidSegment } from '../../../services/api.js'

export function getChores(houseId) {
  return get(houseUrl(houseId, 'chores'))
}

export function createChore(houseId, name, intervalDays, effort) {
  return post(houseUrl(houseId, 'chores'), { name, intervalDays, effort })
}

// The housemate who does this chore next: { id, name }.
// async, so an invalid chore id becomes a rejected promise (one "Unknown" row) instead of a throw that stops the whole list
export async function getAssignee(houseId, choreId) {
  return get(houseUrl(houseId, `chores/${uuidSegment(choreId, 'chore')}/assignee`))
}
