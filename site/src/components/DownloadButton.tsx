import { createContext, useContext, useEffect, useRef, useState } from 'react'
import { DOWNLOAD_URL } from '../i18n/strings'
import type { Strings } from '../i18n/strings'
import { asset } from '../asset'
import { Poke } from '../poke/Poke'
import './download.css'

/** Texts of the QR dialog, provided once by the app. */
export const QrText = createContext<Strings['qr'] | null>(null)

interface Props {
  label: string
  version: string | null
  small?: boolean
}

/** Only Android phones download straight away; anyone else gets a code to scan with their phone. */
function wantsQr(): boolean {
  if (typeof navigator === 'undefined') return false
  return !/Android/i.test(navigator.userAgent)
}

function isIos(): boolean {
  if (typeof navigator === 'undefined') return false
  return /iPhone|iPad|iPod/i.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)
}

export function DownloadButton({ label, version, small }: Props) {
  const qr = useContext(QrText)
  const [open, setOpen] = useState(false)
  return (
    <>
      <a
        className={small ? 'dl dl--small' : 'dl'}
        href={DOWNLOAD_URL}
        rel="noopener"
        onClick={(e) => {
          if (qr && wantsQr()) {
            e.preventDefault()
            setOpen(true)
          }
        }}
      >
        <svg className="dl__icon" viewBox="0 0 24 24" aria-hidden="true">
          <path d="M12 4v11m0 0-4.5-4.5M12 15l4.5-4.5M5 19.5h14" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" />
        </svg>
        <span className="dl__label">{label}</span>
        {version && <span className="dl__version">v{version}</span>}
      </a>
      {open && qr && <QrDialog qr={qr} onClose={() => setOpen(false)} />}
    </>
  )
}

function QrDialog({ qr, onClose }: { qr: Strings['qr']; onClose: () => void }) {
  const ref = useRef<HTMLDialogElement>(null)
  useEffect(() => {
    const d = ref.current
    if (!d) return
    if (typeof d.showModal === 'function') d.showModal()
    else d.setAttribute('open', '')
  }, [])
  return (
    <dialog
      ref={ref}
      className="qr"
      aria-labelledby="qr-title"
      onClose={onClose}
      onClick={(e) => { if (e.target === e.currentTarget) ref.current?.close() }}
    >
      <Poke className="qr__poke" size={108} />
      <div className="qr__in">
        <h2 id="qr-title">{qr.title}</h2>
        <span className="qr__code">
          <img src={asset('img/qr-download.svg')} width="220" height="220" alt="" />
          <i className="qr__scan" aria-hidden="true" />
        </span>
        <p>{qr.text}</p>
        {isIos() && <p className="qr__ios">{qr.ios}</p>}
        <p className="qr__actions">
          <a href={DOWNLOAD_URL} rel="noopener" onClick={() => ref.current?.close()}>{qr.here}</a>
          <button type="button" onClick={() => ref.current?.close()}>{qr.close}</button>
        </p>
      </div>
    </dialog>
  )
}
