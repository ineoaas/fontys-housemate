import { post } from '../../../services/api.js'

export function createHouse(houseName, name, email) {
  return post('/houses', { houseName, name, email })
}

export function joinHouse(joinCode, name, email) {
  return post('/users', { joinCode, name, email })
}
