import { test, expect } from '@playwright/test'
import { createHouseThroughUi, uniqueEmail } from './helpers.js'

// Main flow 8: share costs with a housemate, evenly and with custom amounts, and see who owes who
test('logExpenses_evenAndCustomSplit_showsNetBalanceWithHousemate', async ({ page, request }) => {
  await createHouseThroughUi(page, { houseName: 'Main Street', name: 'Inci' })
  // Justin joins through the API: the join flow has its own test
  const joinCode = await page.getByText(/^[A-Z0-9]{6}$/).textContent()
  const joined = await request.post('/users', { data: { joinCode, name: 'Justin', email: uniqueEmail('Justin') } })
  expect(joined.status()).toBe(201)
  await page.getByRole('button', { name: 'Expenses' }).click()

  // Inci pays €10.01 and splits it evenly: she joined first, so the extra cent is hers
  await page.getByLabel('What did you buy').fill('Weekly shop')
  await page.getByLabel('Amount', { exact: true }).fill('10.01')
  await page.getByRole('button', { name: 'Groceries' }).click()
  await page.getByRole('button', { name: 'Add expense' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: 'Weekly shop' })).toContainText('split 2 ways, your share €5.01')

  // Justin pays €20.00, of which €12.00 is for Inci
  await page.getByLabel('What did you buy').fill('Pizza night')
  await page.getByLabel('Amount', { exact: true }).fill('20')
  await page.getByRole('button', { name: 'Takeaway' }).click()
  await page.getByRole('group', { name: 'Paid by' }).getByRole('button', { name: 'Justin' }).click()
  await page.getByRole('button', { name: 'Custom amounts' }).click()
  await page.getByLabel('Your share').fill('12')
  await page.getByLabel("Justin's share").fill('8')
  await page.getByRole('button', { name: 'Add expense' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: 'Pizza night' })).toContainText('your share €12.00')

  // Inci owes €12.00 and gets €5.00 back
  await page.getByRole('button', { name: 'Balances' }).click()
  await expect(page.getByRole('listitem').filter({ hasText: 'You owe Justin' })).toContainText('€7.00')
  await expect(page.getByRole('region', { name: 'Your balance' })).toContainText('€7.00')
})
