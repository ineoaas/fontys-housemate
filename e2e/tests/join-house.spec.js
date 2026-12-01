import { test, expect } from '@playwright/test'
import { formWithHeading, uniqueEmail } from './helpers.js'

// Main flow 2: a housemate joins an existing house with its join code
test('joinHouse_validJoinCode_showsDashboardListingBothHousemates', async ({ page, request }) => {
  // Arrange through the API: the create-house flow has its own test
  const response = await request.post('/houses', {
    data: { houseName: 'Main Street', name: 'Inci', email: uniqueEmail('Inci') },
  })
  expect(response.status()).toBe(201)
  const { joinCode } = await response.json()

  await page.goto('/')
  const form = formWithHeading(page, 'Join a house')
  // Lowercase on purpose: the backend accepts codes in any case
  await form.getByLabel('Join code').fill(joinCode.toLowerCase())
  await form.getByLabel('Your name').fill('Justin')
  await form.getByLabel('Email').fill(uniqueEmail('Justin'))
  await form.getByRole('button', { name: 'Join house' }).click()

  await expect(page.getByRole('heading', { name: 'Welcome, Justin!' })).toBeVisible()
  await expect(page.getByRole('listitem').filter({ hasText: 'Inci' })).toBeVisible()
  await expect(page.getByRole('listitem').filter({ hasText: 'Justin' })).toBeVisible()
})

