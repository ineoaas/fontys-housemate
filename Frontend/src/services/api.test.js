import { http, HttpResponse } from 'msw/http'
import { describe, expect, it } from 'vitest'
import { houseUrl, post } from './api.js'
import { server } from '../test/server.js'

describe('api', () => {
  it('houseUrl_houseIdIsNotUuid_throwsWithoutCallingBackend', () => {
    // No handler is registered, so a request would fail the test (onUnhandledRequest: 'error')
    expect(() => houseUrl('not-a-uuid', 'chores')).toThrow('not-a-uuid is not a valid house ID')
  })

  it('post_backendReturnsErrorText_rejectsWithThatText', async () => {
    server.use(http.post('/houses', () => new HttpResponse('Email is already in use: inci@example.com', { status: 409 })))

    await expect(post('/houses', {})).rejects.toThrow('Email is already in use: inci@example.com')
  })

  it('post_backendReturnsEmptyError_rejectsWithGenericMessage', async () => {
    server.use(http.post('/houses', () => new HttpResponse(null, { status: 500 })))

    await expect(post('/houses', {})).rejects.toThrow('Something went wrong, please try again.')
  })
})
