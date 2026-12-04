import { test, expect } from '@playwright/test'
import { createHouseThroughUi } from './helpers.js'

// Main flow 1, also the dashboard smoke test: create a house and land on the dashboard
test('createHouse_validForm_showsDashboardWithJoinCodeAndCreatorAsHousemate', async ({ page }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })

  // Scoped to the page content: the sidebar also shows the house name
  await expect(page.getByRole('main').getByText('Main Street', { exact: true })).toBeVisible()
  // Join codes are 6 readable characters, see JoinCodeGenerator
  await expect(page.getByText(/^[A-HJ-NP-Z2-9]{6}$/)).toBeVisible()
  await expect(page.getByRole('listitem').filter({ hasText: 'Inci' })).toBeVisible()
})
