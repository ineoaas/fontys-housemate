import { setupServer } from 'msw/node'

// Fake backend for component tests. It has no handlers by default:
// each test adds the responses it needs with server.use(...), so it is clear what the test depends on.
export const server = setupServer()
