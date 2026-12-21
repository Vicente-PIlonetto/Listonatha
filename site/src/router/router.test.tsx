import { describe, expect, it } from 'vitest'
import { matchRoute, toAppPath } from './router'

describe('toAppPath', () => {
  it('strips the deploy base', () => expect(toAppPath('/site/sobre', '/site/')).toBe('/sobre'))
  it('keeps the root', () => expect(toAppPath('/', '/')).toBe('/'))
  it('drops a trailing slash', () => expect(toAppPath('/termos/', '/')).toBe('/termos'))
})

describe('matchRoute', () => {
  it('knows the pages', () => {
    expect(matchRoute('/')).toBe('home')
    expect(matchRoute('/sobre')).toBe('about')
    expect(matchRoute('/cookies')).toBe('cookies')
    expect(matchRoute('/termos')).toBe('terms')
  })
  it('accepts the English slugs too', () => {
    expect(matchRoute('/about')).toBe('about')
    expect(matchRoute('/terms')).toBe('terms')
  })
  it('sends anything else to the 404 page', () => {
    expect(matchRoute('/nada-aqui')).toBe('notFound')
  })
})
