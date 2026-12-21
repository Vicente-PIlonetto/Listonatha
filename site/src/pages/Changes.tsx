import { useEffect, useState } from 'react'
import type { Lang } from '../i18n/lang'
import type { PageStrings } from '../i18n/pages'
import { FEEDBACK_URL } from '../i18n/pages'
import { REPO_URL } from '../i18n/strings'
import { useReleases } from '../release/useLatestRelease'
import { notesFor } from '../release/notes'
import { Notes } from '../release/Notes'
import { CatLoader } from '../loader/CatLoader'

import { formatDate } from '../release/date'

export function Changes({ p, lang }: { p: PageStrings; lang: Lang }) {
  const c = p.changes
  const { releases, status } = useReleases()
  const latestStable = releases.findIndex((r) => !r.pre)
  // A link like /novidades#v1.5.1 opens that version even when it is folded.
  const [hash, setHash] = useState('')
  useEffect(() => {
    const on = () => setHash(decodeURIComponent(location.hash.slice(1)))
    on()
    addEventListener('hashchange', on)
    return () => removeEventListener('hashchange', on)
  }, [])
  return (
    <article className="doc wrap">
      <header className="doc__head">
        <h1>{c.title}</h1>
        <p className="doc__lead">{c.lead}</p>
      </header>
      <div className="changes">
        {status === 'loading' && <CatLoader label={c.loading} />}
        {status === 'error' && (
          <p className="changes__state">
            <a href={`${REPO_URL}/releases`} rel="noopener">{c.error}</a>
          </p>
        )}
        {releases.map((r, i) => {
          // The beta being tested and the latest stable version open; older ones fold up.
          const open = i <= latestStable
          const title = (
            <>
              v{r.version}
              {r.pre && <span className="release__latest">{c.beta}</span>}
              {i === latestStable && <span className="release__latest">{c.latest}</span>}
            </>
          )
          const meta = (
            <p className="release__meta">
              {r.date && <time dateTime={r.date}>{formatDate(r.date, lang)}</time>}
              {r.url && (
                <>
                  {r.date && ' · '}
                  <a href={r.url} rel="noopener">{c.onGithub}</a>
                </>
              )}
            </p>
          )
          return open ? (
            <section key={r.tag} className="release" id={r.tag}>
              <h2>{title}</h2>
              {meta}
              <Notes md={notesFor(r.body, lang)} />
            </section>
          ) : (
            <details key={r.tag} className="release release--old" id={r.tag} open={hash === r.tag}>
              <summary><h2>{title}</h2></summary>
              {meta}
              <Notes md={notesFor(r.body, lang)} />
            </details>
          )
        })}
        <p className="changes__feedback">
          <a href={FEEDBACK_URL} rel="noopener">{c.feedback}</a>
        </p>
      </div>
    </article>
  )
}
