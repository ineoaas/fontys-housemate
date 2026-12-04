import { http, HttpResponse } from 'msw/http'
import { describe, expect, it } from 'vitest'
import { houseUrl, post, uuidSegment } from './api.js'
import { server } from '../test/server.js'

describe('api', () => {
  it('houseUrl_houseIdIsNotUuid_throwsWithoutCallingBackend', () => {
    // No handler is registered, so a request would fail the test (onUnhandledRequest: 'error')
    expect(() => houseUrl('not-a-uuid', 'chores')).toThrow('not-a-uuid is not a valid house ID')
  })

  it('houseUrl_validHouseId_returnsUrlUnderThatHouse', () => {
    expect(houseUrl('6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b', 'chores')).toBe('/houses/6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b/chores')
  })

  it('uuidSegment_validUuid_returnsIt', () => {
    expect(uuidSegment('6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b', 'chore')).toBe('6f1c2a3b-4d5e-4f60-8a7b-9c0d1e2f3a4b')
  })

  // One test per kind of tampered id: path traversal, an absolute URL, and an empty value
  it.each(['../../admin', 'https://evil.example.com', ''])('uuidSegment_notUuid_%s_throws', (id) => {
    expect(() => uuidSegment(id, 'chore')).toThrow(`${id} is not a valid chore ID`)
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
