import { useEffect, useState } from 'react'
import { getBalances } from '../services/balanceService.js'

// Loads the debts in a house, again whenever reloadKey changes; debts is null until the first answer
export function useBalances(houseId, reloadKey) {
  const [debts, setDebts] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    // Ignore an older answer that arrives after a newer request
    let current = true

    async function fetchBalances() {
      try {
        const loaded = await getBalances(houseId)
        if (current) {
          setDebts(loaded)
          setError(null)
        }
      } catch (err) {
        if (current) setError(err.message)
      }
    }

    void fetchBalances()
    return () => {
      current = false
    }
  }, [houseId, reloadKey])

  return { debts, error }
}
