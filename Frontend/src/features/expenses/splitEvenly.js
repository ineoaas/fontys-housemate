import { displayName } from '../../utils/displayName.js'

// Same rule as the backend's ShareAllocator, so the preview shows what will be stored.
// people must be in join order: the cents left over go to whoever joined first.
export function splitEvenly(amountCents, people) {
  const baseShare = Math.floor(amountCents / people.length)
  const centsLeft = amountCents % people.length
  return people.map((person, index) => ({ person, amountCents: baseShare + (index < centsLeft ? 1 : 0) }))
}

// Who pays a cent more or less than the others: { who: 'You and Mia pay', amountCents, each: true }.
// null when everyone pays the same.
export function unevenSplitNote(shares, currentUserId) {
  const highest = shares[0].amountCents
  const paysMore = shares.filter((share) => share.amountCents === highest)
  const paysLess = shares.filter((share) => share.amountCents < highest)
  if (paysLess.length === 0) return null

  // The smaller group is the exception worth mentioning
  const group = paysLess.length < paysMore.length ? paysLess : paysMore
  const names = group.map((share) => displayName(share.person, currentUserId))
  const each = names.length > 1
  const people = each ? `${names.slice(0, -1).join(', ')} and ${names.at(-1)}` : names[0]
  const pays = each || people === 'You' ? 'pay' : 'pays'
  return { who: `${people} ${pays}`, amountCents: group[0].amountCents, each }
}
