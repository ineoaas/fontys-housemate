import { http, HttpResponse } from 'msw/http'
import { describe, expect, it } from 'vitest'
import { createHouse, getChores } from './api.js'
import { server } from './test/server.js'

describe('api', () => {
  it('getChores_houseIdIsNotUuid_throwsWithoutCallingBackend', () => {
    // No handler is registered, so a request would fail the test (onUnhandledRequest: 'error')
    expect(() => getChores('not-a-uuid')).toThrow('not-a-uuid is not a valid house ID')
  })

  it('post_backendReturnsErrorText_rejectsWithThatText', async () => {
    server.use(http.post('/houses', () => new HttpResponse('Email is already in use: inci@example.com', { status: 409 })))

    await expect(createHouse('Main Street', 'Inci', 'inci@example.com')).rejects.toThrow('Email is already in use: inci@example.com')
  })

  it('post_backendReturnsEmptyError_rejectsWithGenericMessage', async () => {
    server.use(http.post('/houses', () => new HttpResponse(null, { status: 500 })))

    await expect(createHouse('Main Street', 'Inci', 'inci@example.com')).rejects.toThrow(
      'Something went wrong, please try again.',
    )
  })
})
