export type Side = 'left' | 'right'

/** Features shown before the phone crosses to the other side again. */
export const STEPS_PER_SIDE = 3

/** Where the phone sits: beside the intro on the right, then switching sides only every few features. */
export function phoneSide(active: number): Side {
  if (active < 0) return 'right'
  return Math.floor(active / STEPS_PER_SIDE) % 2 === 0 ? 'left' : 'right'
}

export type ShotState = 'before' | 'on' | 'after'

/** Screenshot `index` relative to the active step: already passed, on screen, or still to come. */
export function shotState(index: number, active: number): ShotState {
  if (active < 0 || index > active) return 'after'
  return index === active ? 'on' : 'before'
}
