import { useState } from 'react'
import type { PageStrings } from '../i18n/pages'
import { Link, PATHS } from '../router/router'

export const NOTICE_KEY = 'listonatha-site-notice'

function seen(): boolean {
  try {
    return localStorage.getItem(NOTICE_KEY) === '1'
  } catch {
    return false
  }
}

export function CookieNotice({ p }: { p: PageStrings }) {
  const [open, setOpen] = useState(() => !seen())
  if (!open) return null
  const close = () => {
    setOpen(false)
    try {
      localStorage.setItem(NOTICE_KEY, '1')
    } catch {
      /* private mode: it shows again next time */
    }
  }
  return (
    <div className="notice" role="region" aria-label={p.nav.cookies}>
      <p>
        <span className="notice__long">{p.notice.text}</span>
        <span className="notice__short">{p.notice.short}</span> <Link to={PATHS.cookies}>{p.notice.more}</Link>
      </p>
      <button type="button" onClick={close}>{p.notice.ok}</button>
    </div>
  )
}
