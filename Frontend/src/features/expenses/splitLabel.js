// "3 ways", or "1 way" when one person pays everything
export function splitLabel(peopleCount) {
  return peopleCount === 1 ? '1 way' : `${peopleCount} ways`
}
