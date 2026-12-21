import { describe, expect, it } from 'vitest'
import { phoneSide, shotState } from './layout'

describe('phoneSide', () => {
  it('starts on the right next to the intro', () => expect(phoneSide(-1)).toBe('right'))
  it('crosses to the left on the first feature and stays for three', () => {
    expect([0, 1, 2].map(phoneSide)).toEqual(['left', 'left', 'left'])
  })
  it('crosses back only on the fourth feature', () => {
    expect([3, 4, 5].map(phoneSide)).toEqual(['right', 'right', 'right'])
  })
})

describe('shotState', () => {
  it('keeps every screenshot off to the right during the demo', () => {
    expect(shotState(0, -1)).toBe('after')
  })
  it('slides earlier screens out to the left and later ones wait on the right', () => {
    expect(shotState(0, 2)).toBe('before')
    expect(shotState(2, 2)).toBe('on')
    expect(shotState(3, 2)).toBe('after')
  })
})
