// "You" for the logged-in user, otherwise the person's name
export function displayName(person, currentUserId) {
  return person.id === currentUserId ? 'You' : person.name
}
