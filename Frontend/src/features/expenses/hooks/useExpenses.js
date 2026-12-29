import { useEffect, useState } from 'react'
import { getExpenses } from '../services/expenseService.js'

// Loads the expenses of a house, newest first, again whenever reloadKey changes.
// expenses is null until the first answer, so the empty state doesn't flash while loading.
export function useExpenses(houseId, reloadKey) {
  const [expenses, setExpenses] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    // Ignore an older answer that arrives after a newer request
    let current = true

    async function fetchExpenses() {
      try {
        const loaded = await getExpenses(houseId)
        if (current) {
          setExpenses(loaded)
          setError(null)
        }
      } catch (err) {
        if (current) setError(err.message)
      }
    }

    void fetchExpenses()
    return () => {
      current = false
    }
  }, [houseId, reloadKey])

  return { expenses, error }
}
