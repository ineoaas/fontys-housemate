import { useEffect, useState } from 'react'
import { getChores, getTurn } from '../services/choreService.js'

// Loads the chores of a house, each with its current turn (who has it, why, due date, status; null if that failed).
// Change reloadKey to fetch them again (e.g. after creating or completing one).
export function useChores(houseId, reloadKey) {
  const [chores, setChores] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchChores() {
      try {
        const loaded = await getChores(houseId)
        // One failing turn shouldn't hide the whole table, so each lookup may fail on its own
        const turns = await Promise.allSettled(loaded.map((chore) => getTurn(houseId, chore.id)))
        setChores(
          loaded.map((chore, i) => ({
            ...chore,
            turn: turns[i].status === 'fulfilled' ? turns[i].value : null,
          })),
        )
        setError(null)
      } catch (err) {
        setError(err.message)
      }
    }

    void fetchChores()
  }, [houseId, reloadKey])

  return { chores, error }
}
