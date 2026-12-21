import type { CSSProperties } from 'react'
import { useEffect, useRef, useState } from 'react'
import type { Strings } from '../i18n/strings'
import type { PageStrings } from '../i18n/pages'
import { asset } from '../asset'
import { DownloadButton } from '../components/DownloadButton'
import { GuideCard } from '../components/GuideCard'
import { Phone } from '../phone/Phone'
import { PeekingMimi } from '../mimi/Mimi'
import { useActiveStep } from '../hooks/useActiveStep'
import { useMediaQuery } from '../hooks/useMediaQuery'
import { useReducedMotion } from '../hooks/useReducedMotion'
import { phoneSide } from './layout'
import { CoverWall } from './CoverWall'

const LINE = 0.7

/** Scrolls so the middle of step `i` sits just past the activation line. */
function jumpTo(i: number) {
  const el = document.querySelectorAll<HTMLElement>('[data-step]')[i]
  if (!el) return
  const r = el.getBoundingClientRect()
  const top = window.scrollY + r.top + r.height / 2 - window.innerHeight * LINE + 2
  const reduced = matchMedia('(prefers-reduced-motion: reduce)').matches
  window.scrollTo({ top, behavior: reduced ? 'auto' : 'smooth' })
}

/**
 * Intro and usage guide. On wide screens a sticky stage holds the phone and a guide panel side by side;
 * at each step they swap sides, so the screen is never left empty. Narrow screens get the blocks in order.
 */
export function Story({ t, p, version }: { t: Strings; p: PageStrings; version: string | null }) {
  const wide = useMediaQuery('(min-width: 961px)')
  const { ref, active } = useActiveStep<HTMLElement>()
  const side = phoneSide(active)
  const shots = t.features.map((f) => f.shot)
  const reduced = useReducedMotion()

  // On wide screens, one wheel or trackpad gesture inside the guide moves exactly one step.
  // Past the first step going up, or the last going down, the page scrolls normally.
  const activeRef = useRef(active)
  useEffect(() => { activeRef.current = active }, [active])
  useEffect(() => {
    if (!wide) return
    let acc = 0
    let lockedUntil = 0
    let quietTimer = 0
    let quiet = true
    const onWheel = (e: WheelEvent) => {
      if (e.ctrlKey) return
      const cur = activeRef.current
      const count = document.querySelectorAll('[data-step]').length
      const dir = Math.sign(e.deltaY)
      // A gesture ends after 220 ms without wheel events, so trackpad momentum doesn't skip steps,
      // and a gesture that scrolled the page into the guide doesn't also jump a step.
      clearTimeout(quietTimer)
      quietTimer = window.setTimeout(() => { quiet = true }, 220)
      if (cur < 0 || dir === 0 || (dir < 0 && cur === 0) || (dir > 0 && cur === count - 1)) {
        quiet = false
        return
      }
      e.preventDefault()
      if (performance.now() < lockedUntil || !quiet) return
      acc += e.deltaY
      if (Math.abs(acc) < 24) return
      acc = 0
      quiet = false
      lockedUntil = performance.now() + 550
      jumpTo(cur + dir)
    }
    window.addEventListener('wheel', onWheel, { passive: false })
    return () => {
      window.removeEventListener('wheel', onWheel)
      clearTimeout(quietTimer)
    }
  }, [wide])

  // Lean and running Mimi only once the phone has actually crossed, not on page load.
  const firstSide = useRef(side)
  const [moved, setMoved] = useState(false)
  const [crossing, setCrossing] = useState(false)
  useEffect(() => {
    if (side === firstSide.current && !moved) return
    setMoved(true)
    if (reduced) return
    setCrossing(true)
    const timer = setTimeout(() => setCrossing(false), 950)
    return () => clearTimeout(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [side])

  const panelSide = side === 'left' ? 'right' : 'left'
  const shown = Math.max(active, 0)

  return (
    <section className="story" ref={ref} style={{ '--pattern': `url(${asset('img/loader/pattern.png')})` } as CSSProperties}>
      <CoverWall away={wide && active >= 0} />
      {wide && (
        <div className="stage-track">
          <div className={active >= 0 ? 'stage stage--guide' : 'stage'}>
            <div className="wrap stage__in">
              <div className={`stage__phone stage__phone--${side}${moved ? ' stage__phone--moved' : ''}`}>
                <Phone t={t.phone} shots={shots} active={active} />
              </div>

              <div className={`panel panel--${panelSide}${active >= 0 ? ' panel--on' : ''}${crossing ? ' panel--crossing' : ''}`}>
                <span className="panel__mimi">
                  <PeekingMimi label={t.guide.mimi} running={crossing} />
                </span>
                <div className="panel__stack" aria-hidden="true">
                  {t.features.map((f, i) => (
                    <GuideCard
                      key={f.id}
                      f={f}
                      index={i}
                      t={t}
                      as="div"
                      className={i === shown ? 'guide--on' : i < shown ? 'guide--before' : 'guide--after'}
                    />
                  ))}
                </div>
                <nav className="panel__track" aria-label={p.guideIndex}>
                  {t.features.map((f, i) => (
                    <button
                      key={f.id}
                      type="button"
                      className={`track__item${i === active ? ' track__item--on' : ''}${i < active ? ' track__item--done' : ''}`}
                      aria-current={i === active ? 'step' : undefined}
                      onClick={() => jumpTo(i)}
                    >
                      {f.short}
                    </button>
                  ))}
                </nav>
                <p className="panel__keys">{p.keysHint}</p>
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="wrap">
        <div data-nav="top" className={`intro${wide && active >= 0 ? ' intro--away' : ''}`}>
          <h1 className="intro__title">
            <span className="intro__mimi">
              <PeekingMimi label={t.guide.mimi} running={false} pose="lying" />
            </span>
            {t.hero.title}
          </h1>
          <p className="intro__sub">{t.hero.subtitle}</p>
          <div className="intro__cta">
            <DownloadButton label={t.hero.download} version={version} />
            <a href="#instalar">{t.hero.howToInstall}</a>
          </div>
          <p className="intro__req">{t.hero.requirements}</p>
          {!wide && (
            <div className="intro__phone">
              <Phone t={t.phone} />
            </div>
          )}
        </div>

        <div id="guia" className="guide-flow">
          {!wide && (
            <nav className="chips" aria-label={p.guideIndex}>
              {t.features.map((f) => (
                <a key={f.id} href={`#guia-${f.id}`} className="chip">
                  {f.short}
                </a>
              ))}
            </nav>
          )}
          {t.features.map((f, i) => (
            <article key={f.id} id={`guia-${f.id}`} data-step data-nav="step" className={wide ? 'step step--spacer' : 'step'}>
              {wide ? (
                <div className="sr-only">
                  <h3>{f.title}</h3>
                  <p>{f.text}</p>
                  <ul>
                    {f.howTo.map((h) => (
                      <li key={h}>{h.replaceAll('*', '')}</li>
                    ))}
                  </ul>
                </div>
              ) : (
                <>
                  {i === 0 && (
                    <span className="flow__mimi">
                      <PeekingMimi label={t.guide.mimi} running={false} />
                    </span>
                  )}
                  <GuideCard f={f} index={i} t={t} />
                  <img className="step__shot" src={asset(`img/shots/${f.shot}.webp`)} alt={f.alt} loading="lazy" width="540" height="1200" />
                </>
              )}
            </article>
          ))}
        </div>
      </div>
    </section>
  )
}
