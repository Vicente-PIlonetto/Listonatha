import { useState, type CSSProperties } from 'react'
import type { Lang } from '../i18n/lang'
import type { Strings } from '../i18n/strings'
import { REPO_URL } from '../i18n/strings'
import { Link } from '../router/router'
import { useReleases } from '../release/useLatestRelease'
import { highlightsOf, notesFor } from '../release/notes'
import { Inline } from '../release/Notes'
import { formatDate } from '../release/date'
import { BlinkingCat, CatLoader } from '../loader/CatLoader'
import { TesterButton } from '../components/TesterButton'

const VERSIONS = 4
const ITEMS = 6

/** Highlights of the latest versions, read from the GitHub releases; the beta shows up marked "in testing". */
export function Highlights({ t, lang }: { t: Strings; lang: Lang }) {
  const n = t.news
  const { releases, status } = useReleases()
  const shown = releases.slice(0, VERSIONS)
  const [picked, setPicked] = useState(0)
  const r = shown[Math.min(picked, shown.length - 1)]
  const items = r ? highlightsOf(notesFor(r.body, lang)).slice(0, ITEMS) : []

  return (
    <section className="news" id="novidades" data-nav="section">
      <div className="wrap">
        <h2 className="news__title">
          {n.title}
          <BlinkingCat size={34} className="news__cat" />
        </h2>
        <p className="news__lead">{n.lead}</p>
        {status === 'loading' && <CatLoader label={n.loading} />}
        {status === 'error' && (
          <p className="news__state">
            <a href={`${REPO_URL}/releases`} rel="noopener">{n.error}</a>
          </p>
        )}
        {r && (
          <>
            <div className="news__versions" role="tablist" aria-label={n.versions}>
              {shown.map((x, i) => (
                <button
                  key={x.tag}
                  type="button"
                  role="tab"
                  id={`news-tab-${i}`}
                  aria-selected={x === r}
                  aria-controls="news-panel"
                  className={x === r ? 'news__version is-current' : 'news__version'}
                  onClick={() => setPicked(i)}
                >
                  v{x.version}
                  {x.pre && <span className="news__beta"> · {n.beta}</span>}
                </button>
              ))}
            </div>
            {/* key: a new list for each version, so the items come in again. */}
            <div className="news__panel" id="news-panel" role="tabpanel" aria-labelledby={`news-tab-${shown.indexOf(r)}`} key={r.tag}>
              <p className="news__meta">
                {r.date && <time dateTime={r.date}>{formatDate(r.date, lang)}</time>}
                {r.pre && <>{r.date && ' · '}{n.betaNote}</>}
              </p>
              <ol className="news__list">
                {items.map((it, j) => (
                  <li key={j} style={{ '--i': j } as CSSProperties}>
                    <Inline text={it} />
                  </li>
                ))}
              </ol>
              <Link to={`/novidades#${r.tag}`} className="news__all">{n.all}</Link>
            </div>
          </>
        )}
        <div className="news__tester">
          <p>{n.testerText}</p>
          <TesterButton label={n.tester} subject={n.testerSubject} body={n.testerBody} />
        </div>
      </div>
    </section>
  )
}
