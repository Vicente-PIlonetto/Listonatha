// Turns dist/index.html into one ready-made HTML file per page, so search engines and link previews
// see the real content and title, and unknown addresses get a real 404 page (dist/404.html).
// Run after `vite build` and `vite build --ssr src/entry-server.tsx --outDir dist-ssr`.
import { mkdir, readFile, rm, writeFile } from 'node:fs/promises'
import { dirname, join } from 'node:path'
import { pathToFileURL } from 'node:url'
import { JSDOM } from 'jsdom'

const ROOT = new URL('..', import.meta.url).pathname
const DIST = join(ROOT, 'dist')
const BASE = (process.env.BASE_PATH ?? '/').replace(/\/$/, '')
const SITE = process.env.SITE_URL ?? '' // e.g. https://listonatha.pages.dev, for full links in previews
const API = 'https://api.github.com/repos/Vicente-PIlonetto/Listonatha/releases?per_page=12'

const PAGES = [
  ['/', 'pt', 'index.html'],
  ['/sobre', 'pt', 'sobre/index.html'],
  ['/cookies', 'pt', 'cookies/index.html'],
  ['/termos', 'pt', 'termos/index.html'],
  ['/novidades', 'pt', 'novidades/index.html'],
  ['/about', 'en', 'about/index.html'],
  ['/terms', 'en', 'terms/index.html'],
  ['/changes', 'en', 'changes/index.html'],
  ['/apoiadores', 'pt', 'apoiadores/index.html'],
  ['/supporters', 'en', 'supporters/index.html'],
  ['/404', 'pt', '404.html'],
]

// A pretend browser for the components: narrow screen (every guide block written out), no motion.
const dom = new JSDOM('<!doctype html><html><head></head><body></body></html>', { url: 'http://localhost/' })
const w = dom.window
let languages = ['pt-BR']
Object.defineProperty(w.navigator, 'languages', { get: () => languages })
Object.defineProperty(w.navigator, 'language', { get: () => languages[0] })
w.matchMedia = () => ({ matches: false, addEventListener() {}, removeEventListener() {}, addListener() {}, removeListener() {} })
for (const key of ['window', 'document', 'navigator', 'localStorage', 'sessionStorage', 'matchMedia', 'HTMLElement', 'Node', 'Event']) {
  Object.defineProperty(globalThis, key, { value: key === 'window' ? w : w[key], configurable: true, writable: true })
}

const server = await import(pathToFileURL(join(ROOT, 'dist-ssr/entry-server.js')).href)

try {
  const res = await fetch(API, { headers: { Accept: 'application/vnd.github+json' } })
  if (!res.ok) throw new Error(`GitHub ${res.status}`)
  console.log(`prerender: ${server.seedReleases(await res.json())} versions from GitHub`)
} catch (e) {
  console.warn(`prerender: no versions in the HTML (${e.message}); the page loads them in the browser`)
}

try {
  const res = await fetch(server.SELOS_URL)
  if (!res.ok) throw new Error(`selos ${res.status}`)
  console.log(`prerender: ${server.seedSelos(await res.json())} names from selos.json`)
} catch (e) {
  console.warn(`prerender: no supporters in the HTML (${e.message}); the page loads them in the browser`)
}

const template = (await readFile(join(DIST, 'index.html'), 'utf8')).replace(/(href|content)="(img|fonts)\//g, `$1="${BASE}/$2/`)

for (const [path, lang, file] of PAGES) {
  dom.reconfigure({ url: `http://localhost${BASE}${path}` })
  languages = [lang === 'pt' ? 'pt-BR' : 'en']
  const page = server.renderPage(path, lang)
  const out = join(DIST, file)
  await mkdir(dirname(out), { recursive: true })
  await writeFile(out, server.injectPage(template, page, SITE))
  console.log(`prerender: ${file.padEnd(22)} ${page.title}`)
}

await rm(join(ROOT, 'dist-ssr'), { recursive: true, force: true })
