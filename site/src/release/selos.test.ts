import { describe, expect, it } from 'vitest'
import { parseSelos } from './selos'

describe('parseSelos', () => {
  it('reads both lists and keeps only names', () => {
    expect(parseSelos({ apoiador: ['Ana', 3, ''], early_adopter: ['clips1806'], outro: ['x'] })).toEqual({ supporters: ['Ana'], early: ['clips1806'] })
  })
  it('gives empty lists for anything else', () => {
    expect(parseSelos('<html>erro</html>')).toBeNull()
    expect(parseSelos({})).toEqual({ supporters: [], early: [] })
  })
})
