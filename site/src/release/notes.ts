import type { Lang } from '../i18n/lang'

const MARK = /<!--\s*lang:([a-zA-Z-]+)\s*-->/g
const SHA = /^\s*SHA-256:\s*([0-9a-f]{64})\s*$/im

/** The part of a release body in `lang` (bodies mark parts with <!-- lang:pt-BR --> / <!-- lang:en -->), without the hash line. */
export function notesFor(body: string, lang: Lang): string {
  const clean = body.replace(SHA, '').replace(/\r/g, '')
  const parts = clean.split(MARK)
  if (parts.length < 3) return clean.trim()
  // split with a capture group gives [before, code1, text1, code2, text2, ...]
  for (let i = 1; i < parts.length; i += 2) {
    if (parts[i].toLowerCase().startsWith(lang)) return parts[i + 1].trim()
  }
  return parts[2].trim()
}

export function shaOf(body: string): string | null {
  return SHA.exec(body)?.[1].toLowerCase() ?? null
}

export type Block = { kind: 'heading'; text: string } | { kind: 'list'; items: string[] } | { kind: 'paragraph'; text: string }

/** A small subset of Markdown: a line that is only **bold** is a heading, "- " lines are a list, the rest are paragraphs. */
export function parseBlocks(md: string): Block[] {
  const blocks: Block[] = []
  let para: string[] = []
  const flush = () => {
    if (para.length) blocks.push({ kind: 'paragraph', text: para.join(' ') })
    para = []
  }
  for (const raw of md.split('\n')) {
    const line = raw.trim()
    if (!line) {
      flush()
      continue
    }
    const heading = /^\*\*([^*]+)\*\*$/.exec(line) ?? /^#{1,6}\s+(.+)$/.exec(line)
    const item = /^[-*]\s+(.+)$/.exec(line)
    if (heading) {
      flush()
      blocks.push({ kind: 'heading', text: heading[1].trim() })
    } else if (item) {
      flush()
      const last = blocks[blocks.length - 1]
      if (last?.kind === 'list') last.items.push(item[1])
      else blocks.push({ kind: 'list', items: [item[1]] })
    } else {
      para.push(line)
    }
  }
  flush()
  return blocks
}

export type Inline =
  | { kind: 'text'; text: string }
  | { kind: 'bold'; text: string }
  | { kind: 'code'; text: string }
  | { kind: 'link'; text: string; href: string }

const INLINE = /\*\*([^*]+)\*\*|`([^`]+)`|\[([^\]]+)\]\((https:\/\/[^)\s]+)\)/g

export function parseInline(text: string): Inline[] {
  const out: Inline[] = []
  let last = 0
  for (const m of text.matchAll(INLINE)) {
    if (m.index > last) out.push({ kind: 'text', text: text.slice(last, m.index) })
    if (m[1] !== undefined) out.push({ kind: 'bold', text: m[1] })
    else if (m[2] !== undefined) out.push({ kind: 'code', text: m[2] })
    else out.push({ kind: 'link', text: m[3], href: m[4] })
    last = m.index + m[0].length
  }
  if (last < text.length) out.push({ kind: 'text', text: text.slice(last) })
  return out
}

/** The highlights of a release: the first list in its notes ("What's new"), or the first list at all. */
export function highlightsOf(md: string): string[] {
  const first = parseBlocks(md).find((b) => b.kind === 'list')
  return first?.kind === 'list' ? first.items : []
}
