import { get, houseUrl } from '../../../services/api.js'

// One debt per pair that is not square: [{ from: { id, name }, to: { id, name }, amountCents }]
export function getBalances(houseId) {
  return get(houseUrl(houseId, 'balances'))
}
