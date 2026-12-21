// Build-time only: renders each page to HTML (see scripts/prerender.mjs). The browser still runs main.tsx.
import { renderToString } from 'react-dom/server'
import App from './App'
import type { Lang } from './i18n/lang'
import { strings } from './i18n/strings'
import { pages } from './i18n/pages'
import { pageHead } from './i18n/head'
import { matchRoute } from './router/router'
import { CACHE_KEY, toReleases } from './release/useLatestRelease'
import { injectPage, type RenderedPage } from './prerender/inject'
import { SELOS_KEY, SELOS_URL, parseSelos } from './release/selos'

export { injectPage, SELOS_URL }

/** Stores selos.json where the supporters page looks for it. */
export function seedSelos(raw: unknown) {
  const s = parseSelos(raw)
  if (!s) return 0
  sessionStorage.setItem(SELOS_KEY, JSON.stringify({ apoiador: s.supporters, early_adopter: s.early }))
  return s.supporters.length + s.early.length
}

/** Stores GitHub's answer where the page looks for it, so the versions are in the HTML. */
export function seedReleases(raw: unknown) {
  const releases = toReleases(raw)
  if (releases.length) sessionStorage.setItem(CACHE_KEY, JSON.stringify({ v: 2, releases }))
  return releases.length
}

/** Renders the page at the current window address (the caller sets it) in `lang`. */
export function renderPage(path: string, lang: Lang): RenderedPage {
  const route = matchRoute(path)
  const head = pageHead(route, strings[lang], pages[lang])
  return { html: renderToString(<App />), ...head, lang, path: route === 'notFound' ? null : path }
}
