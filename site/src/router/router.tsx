import { useEffect, useState, type AnchorHTMLAttributes, type MouseEvent } from 'react'

export type Route = 'home' | 'about' | 'cookies' | 'terms' | 'changes' | 'supporters' | 'notFound'

const ROUTES: Record<string, Route> = {
  '/': 'home',
  '/sobre': 'about',
  '/about': 'about',
  '/cookies': 'cookies',
  '/termos': 'terms',
  '/terms': 'terms',
  '/novidades': 'changes',
  '/changes': 'changes',
  '/apoiadores': 'supporters',
  '/supporters': 'supporters',
}

/** Canonical path of each page. */
export const PATHS: Record<Exclude<Route, 'notFound'>, string> = {
  home: '/',
  about: '/sobre',
  cookies: '/cookies',
  terms: '/termos',
  changes: '/novidades',
  supporters: '/apoiadores',
}

/** Path inside the site, without the deploy base and the trailing slash. */
export function toAppPath(pathname: string, base: string): string {
  const b = base.endsWith('/') ? base.slice(0, -1) : base
  let p = b && pathname.startsWith(b) ? pathname.slice(b.length) : pathname
  if (!p.startsWith('/')) p = `/${p}`
  if (p.length > 1 && p.endsWith('/')) p = p.slice(0, -1)
  return p
}

export function matchRoute(path: string): Route {
  return ROUTES[path] ?? 'notFound'
}

const BASE = import.meta.env.BASE_URL
const EVENT = 'listonatha:navigate'

export function href(path: string): string {
  const [p, hash] = path.split('#')
  return `${BASE.replace(/\/$/, '')}${p || '/'}${hash ? `#${hash}` : ''}`
}

export function navigate(path: string) {
  window.history.pushState(null, '', href(path))
  window.dispatchEvent(new Event(EVENT))
  const hash = path.split('#')[1]
  requestAnimationFrame(() => {
    const target = hash ? document.getElementById(hash) : null
    if (target) target.scrollIntoView()
    else window.scrollTo(0, 0)
  })
}

export function useRoute(): Route {
  const read = () => matchRoute(toAppPath(window.location.pathname, BASE))
  const [route, setRoute] = useState<Route>(read)
  useEffect(() => {
    const on = () => setRoute(read())
    window.addEventListener('popstate', on)
    window.addEventListener(EVENT, on)
    return () => {
      window.removeEventListener('popstate', on)
      window.removeEventListener(EVENT, on)
    }
  }, [])
  return route
}

/** Link inside the site: no page reload, scrolls to a #section when given. */
export function Link({ to, onClick, ...rest }: { to: string } & AnchorHTMLAttributes<HTMLAnchorElement>) {
  const go = (e: MouseEvent<HTMLAnchorElement>) => {
    onClick?.(e)
    if (e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return
    e.preventDefault()
    navigate(to)
  }
  return <a href={href(to)} onClick={go} {...rest} />
}
