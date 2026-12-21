import { describe, expect, it } from 'vitest'
import { injectPage } from './inject'

const TEMPLATE = `<!doctype html>
<html lang="pt-BR">
  <head>
    <title>Velho</title>
    <meta name="description" content="velha" />
    <meta property="og:title" content="Listonatha" />
    <meta property="og:description" content="velha" />
    <meta property="og:image" content="/img/og.png" />
  </head>
  <body>
    <div id="root"></div>
  </body>
</html>`

describe('injectPage', () => {
  const page = { html: '<main>oi</main>', title: 'Sobre nós · Listonatha', description: 'Quem faz & por quê "sim"', lang: 'pt' as const, path: '/sobre' }

  it('puts the rendered page, title, description and language in', () => {
    const out = injectPage(TEMPLATE, page, '')
    expect(out).toContain('<div id="root"><main>oi</main></div>')
    expect(out).toContain('<title>Sobre nós · Listonatha</title>')
    expect(out).toContain('<meta name="description" content="Quem faz &amp; por quê &quot;sim&quot;" />')
    expect(out).toContain('<meta property="og:title" content="Sobre nós · Listonatha" />')
    expect(out).toContain('<meta property="og:description" content="Quem faz &amp; por quê &quot;sim&quot;" />')
    expect(out).toContain('<html lang="pt-BR">')
  })

  it('sets the English language attribute', () => {
    expect(injectPage(TEMPLATE, { ...page, lang: 'en' }, '')).toContain('<html lang="en">')
  })

  it('adds full addresses when the site address is known', () => {
    const out = injectPage(TEMPLATE, page, 'https://listonatha.pages.dev/')
    expect(out).toContain('<meta property="og:image" content="https://listonatha.pages.dev/img/og.png" />')
    expect(out).toContain('<link rel="canonical" href="https://listonatha.pages.dev/sobre" />')
    expect(out).toContain('<meta property="og:url" content="https://listonatha.pages.dev/sobre" />')
  })

  it('leaves no canonical link for the 404 page', () => {
    expect(injectPage(TEMPLATE, { ...page, path: null }, 'https://x.dev')).not.toContain('canonical')
  })
})
