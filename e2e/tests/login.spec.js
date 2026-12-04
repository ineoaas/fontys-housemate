import { test, expect } from '@playwright/test'
import { formWithHeading, uniqueEmail } from './helpers.js'

// Main flow 4: an existing housemate logs back in with their email and the house's join code,
// and stays logged in after a page refresh
test('login_existingHousemate_showsDashboardAndSurvivesRefresh', async ({ page, request }) => {
  // Arrange through the API: the create-house flow has its own test
  const email = uniqueEmail('Inci')
  const response = await request.post('/houses', { data: { houseName: 'Main Street', name: 'Inci', email } })
  expect(response.status()).toBe(201)
  const { joinCode } = await response.json()

  await page.goto('/')
  const form = formWithHeading(page, 'Log back in')
  await form.getByLabel('Email').fill(email)
  await form.getByLabel('Join code').fill(joinCode)
  await form.getByRole('button', { name: 'Log in' }).click()

  await expect(page.getByRole('heading', { name: 'Welcome, Inci' })).toBeVisible()
  await page.reload()
  await expect(page.getByRole('heading', { name: 'Welcome, Inci' })).toBeVisible()
})
