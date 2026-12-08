import { test, expect } from '@playwright/test'
import { createHouseThroughUi } from './helpers.js'

// Main flow 5: do your chore, see it marked done, and get the credit on the dashboard
test('completeChore_assigneeMarksDone_showsDoneAndOneCredit', async ({ page }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })
  await page.getByRole('button', { name: 'Chores' }).click()
  await page.getByRole('button', { name: 'Add chore' }).click()
  await page.getByLabel('Chore name').fill('Dishes')
  await page.getByLabel('Repeat every (days)').fill('7')
  await page.getByLabel('Effort (1-3)').fill('2')
  await page.getByRole('button', { name: 'Create chore' }).click()

  // Inci is the only housemate, so the chore is hers to mark done
  const row = page.getByRole('row', { name: /dishes/ })
  await row.getByRole('button', { name: 'Mark done' }).click()

  await expect(row.getByText('Done', { exact: true })).toBeVisible()
  await expect(row.getByRole('button')).toHaveCount(0)

  await page.getByRole('button', { name: 'Dashboard' }).click()
  await expect(page.getByText('1 credit', { exact: true })).toBeVisible()
})
