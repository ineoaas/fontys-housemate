import { get, houseUrl } from '../../../services/api.js'

export function getHousemates(houseId) {
  return get(houseUrl(houseId, 'housemates'))
}
