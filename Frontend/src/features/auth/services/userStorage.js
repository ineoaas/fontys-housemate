import { validate as isUuid } from 'uuid'

// Remembers the logged-in housemate on this device, so a page refresh keeps you logged in.
// Storage can be blocked (private mode, disabled cookies), so every access is wrapped in try/catch.
const KEY = 'housemates.user'

export function loadUser() {
  try {
    const user = JSON.parse(localStorage.getItem(KEY))
    // Ignore anything that does not look like a user we saved ourselves
    return user && isUuid(user.id) && isUuid(user.houseId) ? user : null
  } catch {
    return null
  }
}

export function saveUser(user) {
  try {
    localStorage.setItem(KEY, JSON.stringify(user))
  } catch {
    // Not remembered on this device, but the app still works for this visit
  }
}

export function clearUser() {
  try {
    localStorage.removeItem(KEY)
  } catch {
    // Nothing stored, nothing to clear
  }
}
