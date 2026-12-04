import { get, houseUrl, post } from '../../../services/api.js'

export function getChores(houseId) {
  return get(houseUrl(houseId, 'chores'))
}

export function createChore(houseId, name, intervalDays, effort) {
  return post(houseUrl(houseId, 'chores'), { name, intervalDays, effort })
}

// The housemate who does this chore next: { id, name }
export function getAssignee(houseId, choreId) {
  return get(houseUrl(houseId, `chores/${encodeURIComponent(choreId)}/assignee`))
}
