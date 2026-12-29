import { useTopicUpdates } from '../../../hooks/useTopicUpdates.js'

export function choreTopicOf(houseId) {
  return `/topic/houses/${houseId}/chores`
}

// Calls onChange when a housemate changes a chore in our house
export function useChoreUpdates(houseId, onChange) {
  useTopicUpdates(choreTopicOf(houseId), onChange)
}
