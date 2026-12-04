import { post } from '../../../services/api.js'

// Log back in as an existing housemate with your email and the house's join code.
// The backend models this as creating a session (POST /sessions) and returns the user
export function login(email, joinCode) {
  return post('/sessions', { email, joinCode })
}
