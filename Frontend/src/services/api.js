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

// Every id that goes into a URL must pass through here. Ids come from localStorage or from backend
// responses, so a tampered value like "../../admin" could otherwise point the request somewhere else
// (client-side request forgery). Throws before any request is sent when the id is not a UUID.
export function uuidSegment(id, kind) {
  if (!isUuid(id)) {
    throw new Error(`${id} is not a valid ${kind} ID`)
  }
  return encodeURIComponent(id)
}

// URL under one house, e.g. houseUrl(id, 'chores') -> /houses/{id}/chores.
// path must be fixed text or built with uuidSegment.
export function houseUrl(houseId, path) {
  return `/houses/${uuidSegment(houseId, 'house')}/${path}`
}
