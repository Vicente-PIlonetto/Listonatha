import { describe, expect, it } from 'vitest'
import { highlightsOf, notesFor, parseBlocks, parseInline, shaOf } from './notes'

const BODY = `<!-- lang:pt-BR -->
**Novidades**
- Item **um** com \`código\`.
- Item dois.

**Como atualizar:** pelo app.

<!-- lang:en -->
**What's new**
- Item one.

SHA-256: 09a9086e9aba0c3298988ca7ff3f1b1593fa68e9a0e9ed09753719ca548cfbdd
`

describe('notesFor', () => {
  it('keeps only the part in the page language, without the hash line', () => {
    const pt = notesFor(BODY, 'pt')
    expect(pt).toContain('Novidades')
    expect(pt).not.toContain("What's new")
    const en = notesFor(BODY, 'en')
    expect(en).toContain("What's new")
    expect(en).not.toContain('Novidades')
    expect(en).not.toContain('SHA-256')
  })
  it('returns the whole text when there are no language markers', () => {
    expect(notesFor('- só isso\nSHA-256: ' + 'a'.repeat(64), 'en')).toBe('- só isso')
  })
})

describe('shaOf', () => {
  it('finds the SHA-256 line', () => expect(shaOf(BODY)).toBe('09a9086e9aba0c3298988ca7ff3f1b1593fa68e9a0e9ed09753719ca548cfbdd'))
  it('returns null without one', () => expect(shaOf('nada')).toBeNull())
})

describe('parseBlocks', () => {
  it('turns bold-only lines into headings, dashes into lists, the rest into paragraphs', () => {
    expect(parseBlocks(notesFor(BODY, 'pt'))).toEqual([
      { kind: 'heading', text: 'Novidades' },
      { kind: 'list', items: ['Item **um** com `código`.', 'Item dois.'] },
      { kind: 'paragraph', text: '**Como atualizar:** pelo app.' },
    ])
  })
})

describe('parseInline', () => {
  it('splits bold, code and links', () => {
    expect(parseInline('a **b** `c` [d](https://x.y) e')).toEqual([
      { kind: 'text', text: 'a ' },
      { kind: 'bold', text: 'b' },
      { kind: 'text', text: ' ' },
      { kind: 'code', text: 'c' },
      { kind: 'text', text: ' ' },
      { kind: 'link', text: 'd', href: 'https://x.y' },
      { kind: 'text', text: ' e' },
    ])
  })
  it('does not turn non-https links into links', () => {
    expect(parseInline('[x](javascript:alert(1))')[0].kind).toBe('text')
  })
})

describe('highlightsOf', () => {
  it('takes the first list of the notes', () => {
    const md = '**Versão beta** — só testers.\n\n**Novidades**\n- Listas\n- Exportar tudo\n\n**Correções**\n- Tema'
    expect(highlightsOf(md)).toEqual(['Listas', 'Exportar tudo'])
  })

  it('is empty when the notes have no list', () => {
    expect(highlightsOf('Só um parágrafo.')).toEqual([])
  })
})
