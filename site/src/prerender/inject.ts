import type { Lang } from '../i18n/lang'

export interface RenderedPage {
  html: string
  title: string
  description: string
  lang: Lang
  /** Address of the page inside the site; null for the 404 page (no canonical link). */
  path: string | null
}

const esc = (s: string) => s.replace(/&/g, '&amp;').replace(/"/g, '&quot;').replace(/</g, '&lt;').replace(/>/g, '&gt;')

function setMeta(html: string, attr: 'name' | 'property', key: string, value: string): string {
  const re = new RegExp(`<meta ${attr}="${key}" content="[^"]*" />`)
  const tag = `<meta ${attr}="${key}" content="${esc(value)}" />`
  return re.test(html) ? html.replace(re, tag) : html.replace('</head>', `  ${tag}\n  </head>`)
}

/** Fills the built index.html with one page: its markup, title, description, language and, when the site address is known, full links. */
export function injectPage(template: string, page: RenderedPage, siteUrl: string): string {
  let out = template
    .replace('<div id="root"></div>', `<div id="root">${page.html}</div>`)
    .replace(/<title>[^<]*<\/title>/, `<title>${esc(page.title)}</title>`)
    .replace(/<html lang="[^"]*">/, `<html lang="${page.lang === 'pt' ? 'pt-BR' : 'en'}">`)
  out = setMeta(out, 'name', 'description', page.description)
  out = setMeta(out, 'property', 'og:title', page.title)
  out = setMeta(out, 'property', 'og:description', page.description)
  const site = siteUrl.replace(/\/$/, '')
  if (site) {
    out = out.replace(/<meta property="og:image" content="\/?([^"]*)" \/>/, (_, img: string) => `<meta property="og:image" content="${site}/${img}" />`)
    if (page.path !== null) {
      const url = `${site}${page.path}`
      out = setMeta(out, 'property', 'og:url', url)
      out = out.replace('</head>', `  <link rel="canonical" href="${esc(url)}" />\n  </head>`)
    }
  }
  return out
}
