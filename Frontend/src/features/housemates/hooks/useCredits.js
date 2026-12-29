import { useEffect, useState } from 'react'
import { getCredits } from '../services/housemateService.js'

// Credits per housemate id, e.g. { u1: 3, u2: 1 }. Loaded once per houseId.
export function useCredits(houseId) {
  const [credits, setCredits] = useState({})
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchCredits() {
      try {
        const loaded = await getCredits(houseId)
        setCredits(Object.fromEntries(loaded.map((housemate) => [housemate.id, housemate.credits])))
      } catch (err) {
        setError(err.message)
      }
    }

    void fetchCredits()
  }, [houseId])

  return { credits, error }
}
