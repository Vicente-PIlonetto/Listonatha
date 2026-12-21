import { useEffect, useState } from 'react'
import { DownloadButton } from './DownloadButton'

/** Download bar pinned to the bottom on phones once the intro's button has scrolled away. */
export function MobileBar({ label, version }: { label: string; version: string | null }) {
  const [show, setShow] = useState(false)
  useEffect(() => {
    const on = () => setShow(window.scrollY > window.innerHeight * 0.9)
    on()
    window.addEventListener('scroll', on, { passive: true })
    return () => window.removeEventListener('scroll', on)
  }, [])
  return (
    <div className={`mbar${show ? ' mbar--on' : ''}`} aria-hidden={!show}>
      <DownloadButton label={label} version={version} />
    </div>
  )
}
