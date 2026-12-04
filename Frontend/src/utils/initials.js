// First letter of a name, uppercased, for avatars
export function initial(name) {
  return name ? name.trim().charAt(0).toUpperCase() : '?'
}
