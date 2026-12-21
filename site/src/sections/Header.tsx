import { useEffect, useState } from 'react'
import type { Strings } from '../i18n/strings'
import type { PageStrings } from '../i18n/pages'
import { REPO_URL } from '../i18n/strings'
import { asset } from '../asset'
import { DownloadButton } from '../components/DownloadButton'
import { Link, PATHS, type Route } from '../router/router'

interface Props {
  t: Strings
  p: PageStrings
  route: Route
  version: string | null
}

export function Header({ t, p, route, version }: Props) {
  const [open, setOpen] = useState(false)

  useEffect(() => setOpen(false), [route])
  useEffect(() => {
    document.body.classList.toggle('menu-open', open)
    if (!open) return
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && setOpen(false)
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  const items: { to: string; label: string; current: boolean }[] = [
    { to: '/', label: p.nav.home, current: route === 'home' },
    { to: '/#guia', label: p.nav.guide, current: false },
    { to: '/#instalar', label: p.nav.install, current: false },
    { to: PATHS.changes, label: p.nav.changes, current: route === 'changes' },
    { to: PATHS.about, label: p.nav.about, current: route === 'about' },
  ]

  return (
    <header className={`top${open ? ' top--open' : ''}`}>
      <a className="skip" href="#conteudo">{p.nav.skip}</a>
      <div className="wrap top__in">
        <Link className="brand" to="/">
          <img src={asset('img/icon.webp')} alt="" width="30" height="30" />
          Listonatha
        </Link>
        <nav className="top__nav" aria-label="Principal">
          {items.map((i) => (
            <Link key={i.to} to={i.to} aria-current={i.current ? 'page' : undefined}>
              {i.label}
            </Link>
          ))}
          <a href={REPO_URL} rel="noopener">GitHub</a>
        </nav>
        <div className="top__end">
          <span className="top__dl">
            <DownloadButton small label={t.nav.download} version={null} />
          </span>
          <button
            type="button"
            className="burger"
            aria-expanded={open}
            aria-controls="menu"
            aria-label={open ? p.nav.close : p.nav.menu}
            onClick={() => setOpen((o) => !o)}
          >
            <span />
            <span />
          </button>
        </div>
      </div>

      <div id="menu" className="menu" hidden={!open}>
        <nav className="wrap menu__in" aria-label="Menu">
          {items.map((i) => (
            <Link key={i.to} to={i.to} className="menu__link" aria-current={i.current ? 'page' : undefined} onClick={() => setOpen(false)}>
              {i.label}
            </Link>
          ))}
          <a className="menu__link" href={REPO_URL} rel="noopener">GitHub</a>
          <div className="menu__small">
            <Link to={PATHS.cookies} onClick={() => setOpen(false)}>{p.nav.cookies}</Link>
            <Link to={PATHS.terms} onClick={() => setOpen(false)}>{p.nav.terms}</Link>
            <Link to={PATHS.supporters} onClick={() => setOpen(false)}>{p.nav.supporters}</Link>
          </div>
          <DownloadButton label={t.hero.download} version={version} />
        </nav>
      </div>
    </header>
  )
}
