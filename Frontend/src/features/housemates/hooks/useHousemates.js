import { useEffect, useState } from 'react'
import { getHousemates } from '../services/housemateService.js'

// Loads the housemates of a house once per houseId
export function useHousemates(houseId) {
  const [housemates, setHousemates] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchHousemates() {
      try {
        setHousemates(await getHousemates(houseId))
      } catch (err) {
        setError(err.message)
      }
    }

    void fetchHousemates()
  }, [houseId])

  return { housemates, error }
}
