import { describe, expect, it } from 'vitest'
import { detectLang } from './lang'

describe('detectLang', () => {
  it('uses pt for Portuguese browsers', () => expect(detectLang(['pt-BR'])).toBe('pt'))
  it('uses en for English browsers', () => expect(detectLang(['en-US'])).toBe('en'))
  it('falls back to en for other languages', () => expect(detectLang(['fr'])).toBe('en'))
  it('takes the first language it has from the browser list', () => {
    expect(detectLang(['es-ES', 'pt-BR', 'en'])).toBe('pt')
    expect(detectLang(['de', 'en-GB', 'pt'])).toBe('en')
  })
  it('reads pt-PT as Portuguese', () => expect(detectLang(['pt-PT'])).toBe('pt'))
  it('copes with an empty list', () => expect(detectLang([])).toBe('en'))
})
