import { test, expect } from '@playwright/test'
import { createHouseThroughUi } from './helpers.js'

// Main flow 6: a chore marked done shows up in the history with who did it
test('choreHistory_choreMarkedDone_showsInHistoryWithWhoDidIt', async ({ page }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })
  await page.getByRole('button', { name: 'Chores' }).click()
  const history = page.getByRole('region', { name: 'History' })
  await expect(history.getByText('No completed chores yet')).toBeVisible()

  await page.getByRole('button', { name: 'Add chore' }).click()
  await page.getByLabel('Chore name').fill('Dishes')
  await page.getByLabel('Repeat every (days)').fill('7')
  await page.getByLabel('Effort (1-3)').fill('2')
  await page.getByRole('button', { name: 'Create chore' }).click()
  await page.getByRole('row', { name: /dishes/ }).getByRole('button', { name: 'Mark done' }).click()

  const entry = history.getByRole('table').getByRole('row', { name: /dishes/ })
  await expect(entry).toBeVisible()
  await expect(entry.getByText('Inci')).toBeVisible()

  // Filtering on the only chore still shows it
  await history.getByLabel('Chore').selectOption({ label: 'Dishes' })
  await expect(entry).toBeVisible()
})
