import { test, expect } from '@playwright/test'
import { createHouseThroughUi } from './helpers.js'

// Main flow 3 (the MVP): add a recurring chore and see it in the house's chore list
test('createChore_validForm_showsChoreInList', async ({ page }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })
  await page.getByRole('button', { name: 'Chores' }).click()
  await page.getByRole('button', { name: 'Add chore' }).click()

  await page.getByLabel('Chore name').fill('Dishes')
  await page.getByLabel('Repeat every (days)').fill('1')
  await page.getByLabel('Effort (1-3)').fill('2')
  await page.getByRole('button', { name: 'Create chore' }).click()

  // The backend stores chore names in lowercase
  const row = page.getByRole('row', { name: /dishes/ })
  await expect(row.getByText('Every day')).toBeVisible()
  // Inci is the only housemate, so the new chore is hers
  await expect(row.getByText('You')).toBeVisible()
})
