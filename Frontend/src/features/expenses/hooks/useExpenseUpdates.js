import { useTopicUpdates } from '../../../hooks/useTopicUpdates.js'

export function expenseTopicOf(houseId) {
  return `/topic/houses/${houseId}/expenses`
}

// Calls onChange when a housemate logs an expense in our house
export function useExpenseUpdates(houseId, onChange) {
  useTopicUpdates(expenseTopicOf(houseId), onChange)
}
