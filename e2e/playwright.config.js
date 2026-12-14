import { defineConfig, devices } from '@playwright/test'

// End-to-end tests for the whole stack: browser -> frontend -> Spring Boot backend -> PostgreSQL.
// One test per main user flow; everything else is tested lower in the pyramid.
//
// Ways to run (start the backend first, see README):
//   npm test                                     against the Vite dev server (started automatically)
//   npm run test:acc                             against the acceptance stack on 8081 (what CI does)
//   BASE_URL=http://localhost:8080 npm test      against the dev Docker Compose stack
//
// Every run uses desktop Chromium plus a phone-sized viewport, because housemates will use phones.
// `npm run test:all-browsers` adds Firefox and WebKit (before final delivery).
const baseURL = process.env.BASE_URL ?? 'http://localhost:5173'
const allBrowsers = Boolean(process.env.ALL_BROWSERS)

const projects = [
  { name: 'chromium', use: { ...devices['Desktop Chrome'] } },
  { name: 'phone', use: { ...devices['Pixel 7'] } },
]
if (allBrowsers) {
  projects.push(
    { name: 'firefox', use: { ...devices['Desktop Firefox'] } },
    { name: 'webkit', use: { ...devices['Desktop Safari'] } },
  )
}

export default defineConfig({
  testDir: './tests',
  globalSetup: './global-setup.js',
  // No retries: a test that only passes on a second try is flaky and must be fixed, not hidden
  retries: 0,
  forbidOnly: Boolean(process.env.CI),
  reporter: process.env.CI ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: {
    baseURL,
    // Keeps a trace of every failed test: open it with `npx playwright show-trace <file>`
    trace: 'retain-on-failure',
  },
  projects,
  // Only start Vite when no BASE_URL is given (the Compose stack serves the frontend itself)
  webServer: process.env.BASE_URL
    ? undefined
    : {
        command: 'npm run dev',
        cwd: '../Frontend',
        url: 'http://localhost:5173',
        reuseExistingServer: true,
      },
})
