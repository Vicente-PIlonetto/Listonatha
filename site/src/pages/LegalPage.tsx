import type { ReactNode } from 'react'
import type { LegalSection } from '../i18n/pages'

/** Shared layout for About, Cookies and Terms: title, date, lead, a section index and the sections. */
export function LegalPage({ title, lead, updated, sections, children }: { title: string; lead: string; updated?: string; sections: LegalSection[]; children?: ReactNode }) {
  const id = (i: number) => `parte-${i + 1}`
  return (
    <article className="doc wrap">
      <header className="doc__head">
        <h1>{title}</h1>
        {updated && <p className="doc__date">{updated}</p>}
        <p className="doc__lead">{lead}</p>
      </header>
      <div className="doc__body">
        <nav className="doc__toc">
          <ol>
            {sections.map((s, i) => (
              <li key={s.title}>
                <a href={`#${id(i)}`}>{s.title}</a>
              </li>
            ))}
          </ol>
        </nav>
        <div className="doc__main">
          {children}
          {sections.map((s, i) => (
            <section key={s.title} id={id(i)} className="doc__section">
              <h2>{s.title}</h2>
              {s.paragraphs.map((para) => (
                <p key={para}>{para}</p>
              ))}
            </section>
          ))}
        </div>
      </div>
    </article>
  )
}
