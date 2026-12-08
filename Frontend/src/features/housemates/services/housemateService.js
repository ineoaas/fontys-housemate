import { get, houseUrl } from '../../../services/api.js'

export function getHousemates(houseId) {
  return get(houseUrl(houseId, 'housemates'))
}

// One credit per chore a housemate did: [{ id, name, credits }]
export function getCredits(houseId) {
  return get(houseUrl(houseId, 'credits'))
}
