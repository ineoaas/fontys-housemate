import { afterEach, describe, expect, it } from 'vitest'
import { clearUser, loadUser, saveUser } from './userStorage.js'

const user = {
  id: '0b6f4c1e-2a3d-4e5f-8a7b-9c0d1e2f3a4b',
  name: 'Inci',
  houseId: '6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b',
  houseName: 'Main Street',
  joinCode: 'ABC123',
}

describe('userStorage', () => {
  afterEach(() => localStorage.clear())

  it('loadUser_afterSave_returnsSameUser', () => {
    saveUser(user)

    expect(loadUser()).toEqual(user)
  })

  it('loadUser_afterClear_returnsNull', () => {
    saveUser(user)
    clearUser()

    expect(loadUser()).toBeNull()
  })

  it('loadUser_storedValueIsNotJson_returnsNull', () => {
    localStorage.setItem('housemates.user', '{not json')

    expect(loadUser()).toBeNull()
  })

  it('loadUser_storedUserHasNoValidHouseId_returnsNull', () => {
    localStorage.setItem('housemates.user', JSON.stringify({ ...user, houseId: 'not-a-uuid' }))

    expect(loadUser()).toBeNull()
  })
})
