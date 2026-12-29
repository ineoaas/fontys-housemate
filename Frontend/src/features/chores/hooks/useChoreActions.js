import { useState } from 'react'
import { completeChore, requestSwap } from '../services/choreService.js'

// Mark done, cover for a housemate, or ask for a swap, as the logged-in user.
// busyChoreId disables that row's buttons while its request runs; onChanged reloads the chores afterwards.
export function useChoreActions(user, onChanged) {
  const [busyChoreId, setBusyChoreId] = useState(null)
  const [error, setError] = useState(null)

  async function run(choreId, action) {
    setBusyChoreId(choreId)
    setError(null)
    try {
      await action()
      onChanged()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusyChoreId(null)
    }
  }

  // Also used to cover: the logged-in user did it, so they get the credit
  function markDone(chore) {
    return run(chore.id, () => completeChore(user.houseId, chore.id, user.id))
  }

  function swap(chore) {
    return run(chore.id, () => requestSwap(user.houseId, chore.id, user.id))
  }

  return { markDone, swap, busyChoreId, error }
}
