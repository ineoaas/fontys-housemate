import { useEffect, useState } from 'react'
import { getAssignee, getChores } from '../services/choreService.js'

// Loads the chores of a house, each with the housemate who does it next (assignee, or null if that failed).
// Change reloadKey to fetch them again (e.g. after creating one).
export function useChores(houseId, reloadKey) {
  const [chores, setChores] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    async function fetchChores() {
      try {
        const loaded = await getChores(houseId)
        // One failing assignee shouldn't hide the whole table, so each lookup may fail on its own
        const assignees = await Promise.allSettled(loaded.map((chore) => getAssignee(houseId, chore.id)))
        setChores(
          loaded.map((chore, i) => ({
            ...chore,
            assignee: assignees[i].status === 'fulfilled' ? assignees[i].value : null,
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
