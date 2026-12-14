// Runs once before all tests: fail fast with a clear message if the backend isn't running,
// instead of every test timing out on API calls.
// With BASE_URL the stack serves the API itself, otherwise Vite forwards to the backend on 8080
const BACKEND_URL = process.env.BASE_URL ?? 'http://localhost:8080'

export default async function globalSetup() {
  try {
    // Any HTTP response (even 404) means the server is up
    await fetch(BACKEND_URL)
  } catch {
    throw new Error(
      `Backend is not reachable at ${BACKEND_URL}.\n` +
        'Start it from the Backend folder with `docker compose up -d --build`\n' +
        '(or `docker compose up -d database` and run the app from IntelliJ).\n' +
        'For `npm run test:acc`, start the acceptance stack (see docker-compose.acceptance.yml).',
    )
  }
}
