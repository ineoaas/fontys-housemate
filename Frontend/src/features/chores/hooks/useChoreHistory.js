import { useEffect, useState } from 'react'
import { getChoreHistory } from '../services/choreService.js'

// Loads the house's completed chores, newest first, again whenever a filter or reloadKey changes.
// completions is null until the first answer, so the empty state doesn't flash while loading.
export function useChoreHistory(houseId, { choreId, doneById }, reloadKey) {
  const [completions, setCompletions] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    // Ignore an older answer that arrives after the filters already changed again
    let current = true

    async function fetchHistory() {
      try {
        const loaded = await getChoreHistory(houseId, { choreId, doneById })
        if (current) {
          setCompletions(loaded)
          setError(null)
        }
      } catch (err) {
        if (current) setError(err.message)
      }
    }

    void fetchHistory()
    return () => {
      current = false
    }
  }, [houseId, choreId, doneById, reloadKey])

  return { completions, error }
}
