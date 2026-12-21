import { describe, expect, it } from 'vitest'
import { pickTarget, keyDirection } from './useArrowNav'

describe('pickTarget', () => {
  const stops = [0, 900, 1800, 2700]
  it('goes to the next stop below the current position', () => {
    expect(pickTarget(stops, 0, 1)).toBe(900)
    expect(pickTarget(stops, 1000, 1)).toBe(1800)
  })
  it('goes to the previous stop above the current position', () => {
    expect(pickTarget(stops, 1000, -1)).toBe(900)
    expect(pickTarget(stops, 900, -1)).toBe(0)
  })
  it('ignores stops a few pixels away, so a stop it already sits on counts as here', () => {
    expect(pickTarget(stops, 898, 1)).toBe(1800)
    expect(pickTarget(stops, 903, -1)).toBe(0)
  })
  it('returns null at either end', () => {
    expect(pickTarget(stops, 2700, 1)).toBeNull()
    expect(pickTarget(stops, 0, -1)).toBeNull()
  })
  it('works with stops out of order', () => {
    expect(pickTarget([1800, 0, 900], 0, 1)).toBe(900)
  })
})

describe('keyDirection', () => {
  const key = (k: string, extra: Partial<KeyboardEvent> = {}) => ({ key: k, altKey: false, ctrlKey: false, metaKey: false, shiftKey: false, ...extra }) as KeyboardEvent
  it('maps arrows to a direction', () => {
    expect(keyDirection(key('ArrowDown'))).toBe(1)
    expect(keyDirection(key('ArrowRight'))).toBe(1)
    expect(keyDirection(key('ArrowUp'))).toBe(-1)
    expect(keyDirection(key('ArrowLeft'))).toBe(-1)
  })
  it('leaves other keys and modified arrows alone', () => {
    expect(keyDirection(key('a'))).toBe(0)
    expect(keyDirection(key('ArrowDown', { ctrlKey: true }))).toBe(0)
    expect(keyDirection(key('ArrowLeft', { altKey: true }))).toBe(0)
  })
})
