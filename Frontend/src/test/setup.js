import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterAll, afterEach, beforeAll, beforeEach, vi } from 'vitest'
import { FakeStompClient } from './FakeStompClient.js'
import { server } from './server.js'

// Any request without a handler fails the test, so no test can silently hit a real backend
beforeAll(() => server.listen({ onUnhandledRequest: 'error' }))
afterEach(() => {
  server.resetHandlers()
  cleanup()
})
afterAll(() => server.close())

// No real WebSocket connections in tests
vi.mock('@stomp/stompjs', async () => {
  const fake = await import('./FakeStompClient.js')
  return { Client: fake.FakeStompClient, ReconnectionTimeMode: fake.ReconnectionTimeMode }
})
beforeEach(() => {
  FakeStompClient.instances = []
})
