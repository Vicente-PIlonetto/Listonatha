import { describe, expect, it } from 'vitest'
import { activeFromRects } from './useActiveStep'

const r = (top: number, bottom: number) => ({ top, bottom })

describe('activeFromRects', () => {
  it('is -1 (the demo) while no step has reached the middle', () => {
    expect(activeFromRects([r(900, 1400), r(1400, 1900)], 450)).toBe(-1)
  })
  it('picks the step that contains the middle of the screen', () => {
    expect(activeFromRects([r(-300, 200), r(200, 700), r(700, 1200)], 450)).toBe(1)
  })
  it('keeps the last step once it has passed the middle', () => {
    expect(activeFromRects([r(-1500, -1000), r(-1000, -500)], 450)).toBe(1)
  })
  it('waits until the middle of a step reaches the line', () => {
    expect(activeFromRects([r(-500, 0), r(300, 900)], 450)).toBe(0)
  })
  it('keeps the previous step in a gap between steps', () => {
    expect(activeFromRects([r(-100, 300), r(600, 1000)], 450)).toBe(0)
  })
})
