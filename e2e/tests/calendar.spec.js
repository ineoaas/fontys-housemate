import { test, expect } from '@playwright/test'
import { createHouseThroughUi } from './helpers.js'

// Main flow 7: a chore marked done shows on today in the calendar, with who did it
test('calendar_choreMarkedDone_showsDoneByYouToday', async ({ page }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })
  await page.getByRole('button', { name: 'Chores' }).click()
  await page.getByRole('button', { name: 'Add chore' }).click()
  await page.getByLabel('Chore name').fill('Dishes')
  await page.getByLabel('Repeat every (days)').fill('7')
  await page.getByLabel('Effort (1-3)').fill('2')
  await page.getByRole('button', { name: 'Create chore' }).click()
  const row = page.getByRole('row', { name: /dishes/ })
  await row.getByRole('button', { name: 'Mark done' }).click()
  await expect(row.getByText('Done', { exact: true })).toBeVisible()

  await page.getByRole('button', { name: 'Calendar' }).click()

  const today = page.locator('li[aria-current="date"]')
  await expect(today.getByText('Dishes', { exact: false })).toBeVisible()
  await expect(today.getByText('Done by you')).toBeVisible()
})
