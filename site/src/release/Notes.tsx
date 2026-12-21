import { Fragment } from 'react'
import { parseBlocks, parseInline } from './notes'

export function Inline({ text }: { text: string }) {
  return (
    <>
      {parseInline(text).map((p, i) => {
        if (p.kind === 'bold') return <strong key={i}>{p.text}</strong>
        if (p.kind === 'code') return <code key={i}>{p.text}</code>
        if (p.kind === 'link') return <a key={i} href={p.href} rel="noopener">{p.text}</a>
        return <Fragment key={i}>{p.text}</Fragment>
      })}
    </>
  )
}

/** Release notes as plain HTML: headings, lists and paragraphs. */
export function Notes({ md }: { md: string }) {
  return (
    <div className="notes">
      {parseBlocks(md).map((b, i) => {
        if (b.kind === 'heading') return <h3 key={i}>{b.text}</h3>
        if (b.kind === 'list')
          return (
            <ul key={i}>
              {b.items.map((it, j) => (
                <li key={j}><Inline text={it} /></li>
              ))}
            </ul>
          )
        return <p key={i}><Inline text={b.text} /></p>
      })}
    </div>
  )
}
