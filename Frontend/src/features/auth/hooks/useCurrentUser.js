import { useState } from 'react'
import { clearUser, loadUser, saveUser } from '../services/userStorage.js'

// The logged-in housemate, kept in localStorage so it survives a refresh
export function useCurrentUser() {
  const [user, setUser] = useState(loadUser)

  function logIn(nextUser) {
    saveUser(nextUser)
    setUser(nextUser)
  }

  function logOut() {
    clearUser()
    setUser(null)
  }

  return { user, logIn, logOut }
}
