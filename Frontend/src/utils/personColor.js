const OTHER_COLORS = [2, 3, 4]

// Avatar colour: yellow for the logged-in user, the other housemates cycle through the person colours
export function personColor(personId, currentUserId, index) {
  return personId === currentUserId ? 'you' : OTHER_COLORS[index % OTHER_COLORS.length]
}

// Colour of someone in the house list, so they look the same on every page; unknown people get the first colour
export function housemateColor(person, housemates, currentUserId) {
  const index = housemates.findIndex((housemate) => housemate.id === person.id)
  return personColor(person.id, currentUserId, Math.max(index, 0))
}
