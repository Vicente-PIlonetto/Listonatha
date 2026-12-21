import { describe, expect, it } from 'vitest'
import { strings } from './strings'

const files = Object.keys(import.meta.glob('/public/img/shots/**/*.webp'))

describe('screenshots', () => {
  for (const lang of ['pt', 'en'] as const) {
    it(`${lang} uses screenshots of the app in ${lang}, and they exist`, () => {
      for (const f of strings[lang].features) {
        expect(f.shot.startsWith(`${lang}/`)).toBe(true)
        expect(files).toContain(`/public/img/shots/${f.shot}.webp`)
      }
    })
  }
})
