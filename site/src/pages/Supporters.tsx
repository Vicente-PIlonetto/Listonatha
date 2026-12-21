import { useState } from 'react'
import type { PageStrings } from '../i18n/pages'
import { PIX_CODE, PIX_KEY, SUPPORTER_FORM_URL } from '../i18n/pages'
import { asset } from '../asset'
import { GuideText } from '../components/GuideText'
import { Heart } from '../components/Heart'
import { MimiPose } from '../mimi/Mimi'
import { useSelos } from '../release/selos'
import { Poke } from '../poke/Poke'
import { Ichigo } from '../ichigo/Ichigo'

/** clips1806, our #2 supporter, has Ichigo (the Bleach theme) next to the name. */
const ICHIGO_OWNER = 'clips1806'

const profile = (name: string) => `https://anilist.co/user/${encodeURIComponent(name)}`

function Names({ names, heart }: { names: string[]; heart?: boolean }) {
  return (
    <ul className="people">
      {names.map((n) => (
        <li key={n}>
          <a href={profile(n)} rel="noopener">
            {heart && <Heart />}
            {n}
          </a>
          {heart && n === ICHIGO_OWNER && <Ichigo size={44} className="people__ichigo" />}
        </li>
      ))}
    </ul>
  )
}

export function Supporters({ p }: { p: PageStrings }) {
  const s = p.supporters
  const { selos, status } = useSelos()
  const [copied, setCopied] = useState(false)

  const copy = async () => {
    try {
      await navigator.clipboard.writeText(PIX_CODE)
      setCopied(true)
      setTimeout(() => setCopied(false), 2500)
    } catch {
      /* no clipboard access: the code is on screen to select by hand */
    }
  }

  return (
    <article className="doc wrap">
      <header className="doc__head">
        <h1>{s.title}</h1>
        <p className="doc__lead">{s.lead}</p>
      </header>

      <div className="doc__main">
        <section className="doc__section">
          <h2>{s.supportersTitle}</h2>
          <p>{s.supportersText}</p>
          {status === 'loading' && <p>{s.loading}</p>}
          {status === 'error' && <p>{s.error}</p>}
          {selos && (selos.supporters.length ? <Names names={selos.supporters} heart /> : <p className="people__empty"><Heart /> {s.empty}</p>)}
          <p className="poke-note">
            <Poke whenVisible size={72} sequence={[['sleepy', 800], ['stretch', 450], ['yawn', 700], ['sit', 500], ['trophy', 0]]} />
            <span>{s.poke}</span>
          </p>
          <p className="poke-note">
            <Ichigo size={72} />
            <span>{s.ichigo}</span>
          </p>
        </section>

        {selos && selos.early.length > 0 && (
          <section className="doc__section">
            <h2>{s.earlyTitle}</h2>
            <p>{s.earlyText}</p>
            <Names names={selos.early} />
          </section>
        )}

        <section className="doc__section" id="pix">
          <h2>{s.howTitle}</h2>
          <p><GuideText text={s.how} /></p>
          <p>{s.perks}</p>
          <div className="pix">
            <img src={asset('img/pix.png')} alt="QR Code Pix" width="180" height="180" />
            <div className="pix__text">
              <p className="pix__label">{s.pixLabel}</p>
              <code className="pix__code">{PIX_CODE}</code>
              <button type="button" className="pix__copy" onClick={copy}>
                {copied ? s.copied : s.copy}
              </button>
              <p className="pix__label">{s.key}</p>
              <code className="pix__code">{PIX_KEY}</code>
            </div>
          </div>
          <p>
            <a href={SUPPORTER_FORM_URL} rel="noopener">{s.after}</a>
          </p>
          <MimiPose pose="sitting" className="pix__mimi" />
        </section>
      </div>
    </article>
  )
}
