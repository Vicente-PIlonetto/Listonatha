import { useEffect } from 'react'
import { useLang } from './i18n/lang'
import { pages } from './i18n/pages'
import { pageHead } from './i18n/head'
import { useLatestRelease } from './release/useLatestRelease'
import { useRoute } from './router/router'
import { useArrowNav } from './hooks/useArrowNav'
import { Header } from './sections/Header'
import { Story } from './sections/Story'
import { More } from './sections/More'
import { Install } from './sections/Install'
import { Highlights } from './sections/Highlights'
import { Footer } from './sections/Footer'
import { Faq } from './sections/Faq'
import { Changes } from './pages/Changes'
import { Supporters } from './pages/Supporters'
import { About } from './pages/About'
import { Cookies } from './pages/Cookies'
import { Terms } from './pages/Terms'
import { NotFound } from './pages/NotFound'
import { CookieNotice } from './components/CookieNotice'
import { MobileBar } from './components/MobileBar'
import { QrText } from './components/DownloadButton'
import './sections/sections.css'
import './pages/pages.css'

export default function App() {
  const { lang, t } = useLang()
  const p = pages[lang]
  const { version, sha } = useLatestRelease()
  const route = useRoute()
  useArrowNav(route === 'home')

  useEffect(() => {
    const head = pageHead(route, t, p)
    document.title = head.title
    document.querySelector('meta[name="description"]')?.setAttribute('content', head.description)
  }, [route, t, p])

  return (
    <QrText.Provider value={t.qr}>
      <Header t={t} p={p} route={route} version={version} />
      <main id="conteudo">
        {route === 'home' && (
          <>
            <Story t={t} p={p} version={version} />
            <More t={t} />
            <Highlights t={t} lang={lang} />
            <Install t={t} p={p} version={version} sha={sha} />
            <Faq p={p} />
          </>
        )}
        {route === 'about' && <About p={p} t={t} />}
        {route === 'cookies' && <Cookies p={p} />}
        {route === 'terms' && <Terms p={p} />}
        {route === 'changes' && <Changes p={p} lang={lang} />}
        {route === 'supporters' && <Supporters p={p} />}
        {route === 'notFound' && <NotFound p={p} />}
      </main>
      <Footer t={t} p={p} lang={lang} />
      {route === 'home' && <MobileBar label={t.hero.download} version={version} />}
      <CookieNotice p={p} />
    </QrText.Provider>
  )
}
