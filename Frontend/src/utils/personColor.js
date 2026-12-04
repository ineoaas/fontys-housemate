const OTHER_COLORS = [2, 3, 4]

// Avatar colour: yellow for the logged-in user, the other housemates cycle through the person colours
export function personColor(personId, currentUserId, index) {
  return personId === currentUserId ? 'you' : OTHER_COLORS[index % OTHER_COLORS.length]
}
