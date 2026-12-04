import { validate as isUuid } from 'uuid'

// Shared fetch helpers for the Spring Boot backend. Feature services (features/*/services) build on these.

async function handle(response) {
  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || 'Something went wrong, please try again.')
  }

  return response.json()
}

export async function get(url) {
  return handle(await fetch(url))
}

export async function post(url, data) {
  const response = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  return handle(response)
}

// URL under one house, e.g. houseUrl(id, 'chores') -> /houses/{id}/chores.
// Throws before any request is sent when the id is not a UUID.
export function houseUrl(houseId, path) {
  if (!isUuid(houseId)) {
    throw new Error(`${houseId} is not a valid house ID`)
  }
  return `/houses/${encodeURIComponent(houseId)}/${path}`
}
