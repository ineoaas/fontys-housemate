import { expect } from '@playwright/test'

// Emails must be unique in the database, and the database is not reset between runs
export function uniqueEmail(name) {
  return `${name.toLowerCase()}+${Date.now()}-${Math.random().toString(36).slice(2, 8)}@example.com`
}

// The home page has a create form and a join form with the same field labels, so scope to one form
export function formWithHeading(page, heading) {
  return page.locator('form').filter({ has: page.getByRole('heading', { name: heading }) })
}

// Every test starts on the home page by creating a house; each test gets a fresh browser, so nobody is logged in yet
export async function createHouseThroughUi(page, { houseName, name }) {
  await page.goto('/')
  const form = formWithHeading(page, 'Create a house')
  await form.getByLabel('House name').fill(houseName)
  await form.getByLabel('Your name').fill(name)
  await form.getByLabel('Email').fill(uniqueEmail(name))
  await form.getByRole('button', { name: 'Create house' }).click()
  await expect(page.getByRole('heading', { name: `Welcome, ${name}` })).toBeVisible()
}
