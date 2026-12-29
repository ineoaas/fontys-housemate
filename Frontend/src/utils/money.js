// The highest amount the backend accepts: 100,000 euros
export const MAX_AMOUNT_CENTS = 10_000_000

const AMOUNT_PATTERN = /^(\d+)(?:[.,](\d{1,2}))?$/

// "18", "18.5", "18.50" and "18,50" become whole cents; anything else becomes null.
// Works on the text, because 1.15 * 100 is 114.99999999999999 in JavaScript.
export function parseAmountToCents(text) {
  const match = AMOUNT_PATTERN.exec(text.trim())
  if (match === null) return null

  const euros = match[1]
  const cents = (match[2] ?? '').padEnd(2, '0')
  const amountCents = Number(euros + cents)
  return amountCents >= 1 && amountCents <= MAX_AMOUNT_CENTS ? amountCents : null
}

// What is wrong with a typed amount and how to fix it, or null when it is fine
export function amountError(text) {
  const typed = text.trim()
  if (typed === '') return 'Type an amount, like 18.50.'
  if (!AMOUNT_PATTERN.test(typed)) return `"${typed}" is not an amount. Use digits only, like 18.50.`
  if (parseAmountToCents(typed) === null) return 'Use an amount from €0.01 up to €100000.00.'
  return null
}

// 1850 becomes "€18.50"
export function formatCents(amountCents) {
  const digits = String(amountCents).padStart(3, '0')
  return `€${digits.slice(0, -2)}.${digits.slice(-2)}`
}
