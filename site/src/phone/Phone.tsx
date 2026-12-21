import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import type { Strings } from '../i18n/strings'
import { useReducedMotion } from '../hooks/useReducedMotion'
import { asset } from '../asset'
import { useSceneLoop } from './useSceneLoop'
import { shotState } from '../sections/layout'
import { ACCENTS, CAL_COUNTS, CAL_OFFSET, CAL_TODAY, HOME_CARDS, SCENE, SCENE_MS, SCHEDULE_ROWS, SEASON, TARGET } from './scenes'
import type { CSSProperties } from 'react'
import './phone.css'

type Target = 'plus' | 'score' | 'tab'

const TARGET_OF: Record<number, Target | null> = {
  [SCENE.idle]: null,
  [SCENE.toPlus]: 'plus',
  [SCENE.tapPlus]: 'plus',
  [SCENE.toScore]: 'score',
  [SCENE.tapScore]: 'score',
  [SCENE.toTab]: 'tab',
  [SCENE.tapTab]: 'tab',
}

/** Bottom bar icons, drawn like the app's: home, schedule, discover, social, you. */
const TAB_ICONS = [
  <path key="h" d="M4 11 12 4l8 7v9h-5v-6H9v6H4z" />,
  <><rect key="c" x="4" y="5" width="16" height="15" rx="2" /><path key="c2" d="M4 10h16M8 3v4m8-4v4" /></>,
  <><circle key="d" cx="12" cy="12" r="8" /><path key="d2" d="m15 9-2 4-4 2 2-4z" /></>,
  <path key="s" d="M4 5h12v9H8l-4 3zM18 9h2v10l-3-2h-7v-2" />,
  <><circle key="y" cx="12" cy="8" r="4" /><path key="y2" d="M4 20c1-4 4-6 8-6s7 2 8 6" /></>,
]

const ACTION_ICONS = [
  <path key="a" d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1-4.4-4.3 6.1-.9z" />,
  <path key="b" d="m4 20 1-4L16 5l3 3L8 19zM14 7l3 3" />,
  <><rect key="c" x="4" y="4" width="16" height="16" rx="2" /><path key="c2" d="m8 14 3-3 2 2 3-3" /></>,
  <path key="d" d="M4 5h12v9H8l-4 3zM18 9h2v10l-3-2h-7v-2" />,
]

const TAPS: number[] = [SCENE.tapPlus, SCENE.tapScore, SCENE.tapTab]

/** Position of `el` inside `root`, ignoring CSS transforms. */
function centerWithin(el: HTMLElement, root: HTMLElement): { x: number; y: number } {
  let x = el.offsetWidth / 2
  let y = el.offsetHeight / 2
  let node: HTMLElement | null = el
  while (node && node !== root) {
    x += node.offsetLeft
    y += node.offsetTop
    node = node.offsetParent as HTMLElement | null
  }
  return { x, y }
}

interface Props {
  t: Strings['phone']
  /** Screenshots that can cover the demo (file names in img/shots). */
  shots?: string[]
  /** Index of the screenshot shown now; -1 plays the animated demo. */
  active?: number
}

const SCORES = ['S', 'A+', 'A', 'B', 'C', 'D']

/** What the visitor changed after taking over the demo. */
interface Live {
  done: number[]
  score: (string | null)[]
  /** 0 list, 1 schedule, 2 discover, 3 you. */
  page: number
  cal: boolean
  day: number
  want: boolean[]
  accent: number
  fav: boolean
  detail: boolean
  view: 0 | 1 | 2
  viewSheet: boolean
  picker: number | null
  toast: { text: string; key: number } | null
  bump: { card: number; key: number } | null
}

export function Phone({ t, shots = [], active = -1 }: Props) {
  const reduced = useReducedMotion()
  const [live, setLive] = useState<Live | null>(null)
  const scene = useSceneLoop(SCENE_MS, reduced || active >= 0 || live !== null)

  const screen = useRef<HTMLDivElement>(null)
  const refs = {
    plus: useRef<HTMLButtonElement>(null),
    score: useRef<HTMLButtonElement>(null),
    tab: useRef<HTMLSpanElement>(null),
  }
  const [finger, setFinger] = useState<{ x: number; y: number } | null>(null)

  const target = TARGET_OF[scene] ?? null
  useLayoutEffect(() => {
    const el = target && refs[target].current
    if (!el || !screen.current) return setFinger(null)
    setFinger(centerWithin(el, screen.current))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [target])

  const logged = scene >= SCENE.tapPlus
  const rated = scene >= SCENE.tapScore
  const tapping = !live && TAPS.includes(scene)

  // The first tap takes over the demo, starting from what it shows at that moment.
  const take = (): Live =>
    live ?? {
      done: HOME_CARDS.map((c, i) => (i === TARGET && logged ? c.done + 1 : c.done)),
      score: HOME_CARDS.map((c, i) => (i === TARGET && rated ? 'A+' : c.score)),
      page: scene >= SCENE.tapTab ? 1 : 0,
      cal: false,
      day: CAL_TODAY,
      want: SEASON.map(() => false),
      accent: 0,
      fav: false,
      detail: false,
      view: 0,
      viewSheet: false,
      picker: null,
      toast: null,
      bump: null,
    }
  const plus = (i: number) => {
    const n = Date.now()
    const l = take()
    const c = HOME_CARDS[i]
    if (l.done[i] >= c.total) return setLive({ ...l, toast: { text: t.completed, key: n } })
    const done = l.done.map((d, j) => (j === i ? d + 1 : d))
    const finished = done[i] === c.total
    setLive({ ...l, done, bump: { card: i, key: n }, picker: finished ? i : null, toast: finished ? { text: t.completed, key: n } : l.toast })
  }
  const openScore = (i: number) => setLive({ ...take(), picker: i })
  const pick = (value: string) => {
    const l = take()
    if (l.picker === null) return
    const score = l.score.map((s, j) => (j === l.picker ? value : s))
    setLive({ ...l, score, picker: null, toast: { text: `${t.saved} · ${value}`, key: Date.now() } })
  }
  const PAGE_OF_TAB = [0, 1, 2, -1, 3]
  const tab = (i: number) => {
    const l = take()
    const page = PAGE_OF_TAB[i]
    setLive(page >= 0 ? { ...l, page, picker: null, viewSheet: false, detail: false } : { ...l, toast: { text: t.onlyInApp, key: Date.now() } })
  }
  const toast = (l: Live, text: string): Live => ({ ...l, toast: { text, key: Date.now() } })

  const toastKey = live?.toast?.key
  useEffect(() => {
    if (!toastKey) return
    const timer = setTimeout(() => setLive((l) => (l && l.toast?.key === toastKey ? { ...l, toast: null } : l)), 1900)
    return () => clearTimeout(timer)
  }, [toastKey])

  const page = live ? live.page : scene >= SCENE.tapTab ? 1 : 0
  const onSchedule = page === 1
  const accent = ACCENTS[live?.accent ?? 0]
  const toastText = live ? live.toast?.text : scene === SCENE.tapScore ? `${t.saved} · A+` : undefined

  return (
    <div className={`phone${live ? ' phone--live' : ''}`} role="img" aria-label={t.label} style={{ '--accent': accent } as CSSProperties}>
      <div className="phone__frame">
        <div className="phone__screen" ref={screen} aria-hidden="true">
          <div className="ps-status">
            <span>14:27</span>
            <span className="ps-status__icons">
              <i className="ps-dot" /> <i className="ps-wifi" /> <i className="ps-batt" />
            </span>
          </div>

          <div className={`ps-track${onSchedule ? ' ps-track--schedule' : ''}`} style={{ transform: `translateX(calc(var(--pw) * ${-page}))` }}>
            {/* Home */}
            <section className="ps-page">
              <header className="ps-top ps-top--list">
                <svg viewBox="0 0 24 24" className="ps-ic"><path d="M20 12H5m6-6-6 6 6 6" /></svg>
                <b>{t.anime}</b>
                <span className="ps-top__icons">
                  <svg viewBox="0 0 24 24" className="ps-ic"><circle cx="10" cy="10" r="6" /><path d="m15 15 5 5" /></svg>
                  <button type="button" tabIndex={-1} className="ps-iconbtn" onClick={() => setLive({ ...take(), viewSheet: true, picker: null })}>
                    <svg viewBox="0 0 24 24" className="ps-ic"><path d="M4 7h16M7 12h10M10 17h4" /></svg>
                  </button>
                  <svg viewBox="0 0 24 24" className="ps-ic ps-ic--fill"><circle cx="12" cy="5" r="2" /><circle cx="12" cy="12" r="2" /><circle cx="12" cy="19" r="2" /></svg>
                </span>
              </header>
              <div className="ps-section">
                <span className="ps-section__icon" />
                <b>{t.watching}</b>
                <span className="ps-count">9</span>
              </div>
              <div className={`ps-grid ps-grid--${live?.view ?? 0}`}>
                {HOME_CARDS.map((c, i) => {
                  const isTarget = i === TARGET
                  const done = live ? live.done[i] : isTarget && logged ? c.done + 1 : c.done
                  const score = live ? live.score[i] : isTarget && rated ? 'A+' : c.score
                  const fresh = live ? live.score[i] !== c.score : isTarget && rated
                  const bumped = live ? live.bump?.card === i : isTarget && logged
                  const behind = c.behind ? c.behind - done : 0
                  return (
                    <div className="ps-card" key={c.cover}>
                      <div className="ps-cover">
                        <img src={asset(`img/covers/${c.cover}.webp`)} alt="" loading="eager" onClick={i === 0 ? () => setLive({ ...take(), detail: true }) : undefined} className={i === 0 ? 'ps-tappable' : undefined} />
                        {behind > 0 && <span className="ps-behind">+{behind}</span>}
                      </div>
                      <span className="ps-title">{c.title}</span>
                      <span key={bumped ? `b${live?.bump?.key ?? 0}` : 'p'} className={`ps-progress${bumped ? ' ps-progress--bump' : ''}`}>
                        {c.airing ? `Ep. ${done}` : `${done}/${c.total}`}
                      </span>
                      <span className="ps-row">
                        <button
                          type="button"
                          tabIndex={-1}
                          ref={isTarget ? refs.score : undefined}
                          className={`ps-score${score ? '' : ' ps-score--empty'}${fresh ? ' ps-score--new' : ''}`}
                          key={fresh ? `s-${score}` : 's'}
                          onClick={() => openScore(i)}
                        >
                          {score ?? t.rate}
                        </button>
                        <button type="button" tabIndex={-1} ref={isTarget ? refs.plus : undefined} className="ps-plus" onClick={() => plus(i)}>
                          +1
                          {(live ? live.bump?.card === i : isTarget && scene === SCENE.tapPlus) && (
                            <span className="ps-float" key={live?.bump?.key ?? 0}>+1</span>
                          )}
                        </button>
                      </span>
                    </div>
                  )
                })}
              </div>
              {live?.viewSheet && (
                <div className="ps-sheet" onClick={() => setLive({ ...live, viewSheet: false })}>
                  <div className="ps-sheet__panel" onClick={(e) => e.stopPropagation()}>
                    <b>{t.view}</b>
                    <span className="ps-sheet__row">
                      {t.views.map((v, k) => (
                        <button type="button" tabIndex={-1} key={v} className={live.view === k ? 'ps-pickv ps-pickv--wide ps-pickv--on' : 'ps-pickv ps-pickv--wide'} onClick={() => setLive({ ...live, view: k as 0 | 1 | 2, viewSheet: false })}>
                          {v}
                        </button>
                      ))}
                    </span>
                  </div>
                </div>
              )}

            </section>

            {/* Schedule */}
            <section className="ps-page">
              <header className="ps-top ps-top--big"><b>{t.schedule}</b></header>
              <div className="ps-pills">
                <button type="button" tabIndex={-1} className={`ps-pill${live?.cal ? '' : ' ps-pill--on'}`} onClick={() => setLive({ ...take(), cal: false })}>{t.week}</button>
                <button type="button" tabIndex={-1} className={`ps-pill${live?.cal ? ' ps-pill--on' : ''}`} onClick={() => setLive({ ...take(), cal: true })}>{t.calendar}</button>
              </div>
              {live?.cal && (
                <div className="ps-cal">
                  <div className="ps-cal__head"><span>‹</span><b>{t.month}</b><span>›</span></div>
                  <div className="ps-cal__grid">
                    {t.weekdays.map((w, k) => <span key={`w${k}`} className="ps-cal__wd">{w}</span>)}
                    {Array.from({ length: CAL_OFFSET }, (_, k) => <span key={`e${k}`} />)}
                    {CAL_COUNTS.map((n, k) => (
                      <button
                        type="button"
                        tabIndex={-1}
                        key={k}
                        className={`ps-cal__day${k + 1 === CAL_TODAY ? ' ps-cal__day--today' : ''}${k + 1 === live.day ? ' ps-cal__day--on' : ''}`}
                        onClick={() => setLive({ ...live, day: k + 1 })}
                      >
                        <img src={asset(`img/wall/w${(k % 24) + 1}.webp`)} alt="" loading="lazy" />
                        <i>{k + 1}</i>
                        <small>{n}</small>
                      </button>
                    ))}
                  </div>
                  <p className="ps-cal__line">{t.dayLine(live.day, CAL_COUNTS[live.day - 1])}</p>
                  <span className="ps-item__card ps-cal__row">
                    <img src={asset(`img/covers/${SCHEDULE_ROWS[live.day % SCHEDULE_ROWS.length].cover}.webp`)} alt="" />
                    <span className="ps-item__text">
                      <span className="ps-item__title">{SCHEDULE_ROWS[live.day % SCHEDULE_ROWS.length].title}</span>
                      <span className="ps-ep">{t.available(SCHEDULE_ROWS[live.day % SCHEDULE_ROWS.length].ep)}</span>
                    </span>
                  </span>
                </div>
              )}
              {!live?.cal && <>
              <div className="ps-today">
                <img src={asset('img/covers/today.webp')} alt="" />
                <span className="ps-today__label"><small>{t.date}</small> <b>{t.today}</b></span>
                <span className="ps-today__n">5</span>
              </div>
              <ul className="ps-list">
                {SCHEDULE_ROWS.map((r, i) => (
                  <li key={r.cover} className="ps-item" style={{ transitionDelay: onSchedule ? `${180 + i * 70}ms` : '0ms' }}>
                    <span className="ps-time">{r.time}</span>
                    <span className="ps-item__card">
                      <img src={asset(`img/covers/${r.cover}.webp`)} alt="" />
                      <span className="ps-item__text">
                        <span className="ps-item__title">{r.title}</span>
                        <span className={r.inHours === 0 ? 'ps-ep ps-ep--out' : 'ps-ep'}>
                          {r.inHours === 0 ? t.available(r.ep) : t.inHours(r.ep, r.inHours)}
                        </span>
                      </span>
                      {r.inHours === 0 && <i className="ps-new" />}
                    </span>
                  </li>
                ))}
              </ul>
              </>}
            </section>

            {/* Discover */}
            <section className="ps-page">
              <header className="ps-top ps-top--big">
                <b>{t.tabs[2]}</b>
                <span className="ps-top__icons ps-top__icons--plain">
                  <svg viewBox="0 0 24 24" className="ps-ic"><rect x="4" y="4" width="16" height="16" rx="3" /><circle cx="9" cy="9" r="1" className="ps-dotfill" /><circle cx="15" cy="15" r="1" className="ps-dotfill" /><circle cx="15" cy="9" r="1" className="ps-dotfill" /><circle cx="9" cy="15" r="1" className="ps-dotfill" /></svg>
                  <svg viewBox="0 0 24 24" className="ps-ic"><path d="M4 7h10M18 7h2M4 17h4M12 17h8" /><circle cx="16" cy="7" r="2" /><circle cx="10" cy="17" r="2" /></svg>
                </span>
              </header>
              <div className="ps-disc__bar">
                <span className="ps-seg"><span className="ps-seg__on">{t.anime}</span><span>{t.manga}</span></span>
                <span className="ps-searchbox"><svg viewBox="0 0 24 24" className="ps-ic"><circle cx="10" cy="10" r="6" /><path d="m15 15 5 5" /></svg>{t.search}</span>
              </div>
              <button type="button" tabIndex={-1} className="ps-hero" onClick={() => setLive({ ...take(), detail: true })}>
                <img src={asset('img/mock/disc-hero.webp')} alt="" />
              </button>
              <div className="ps-dots">{[0, 1, 2, 3, 4, 5, 6, 7].map((k) => <i key={k} className={k === 1 ? 'on' : undefined} />)}</div>
              <div className="ps-rowhead"><b>{t.season}</b><span>{t.seeAll}</span></div>
              <div className="ps-season">
                {SEASON.map((m, k) => {
                  const on = live?.want[k] ?? false
                  return (
                    <div key={m.img} className="ps-season__item">
                      <img src={asset(`img/mock/${m.img}.webp`)} alt="" />
                      <span className="ps-title">{m.title}</span>
                      <small>TV</small>
                      {m.next ? (
                        <small className="ps-season__next">{t.nextEp}</small>
                      ) : (
                        <button
                          type="button"
                          tabIndex={-1}
                          className={`ps-want${on ? ' ps-want--on' : ''}`}
                          onClick={() => {
                            const l = take()
                            const want = l.want.map((w, j) => (j === k ? !w : w))
                            setLive(want[k] ? toast({ ...l, want }, t.wantSaved) : { ...l, want })
                          }}
                        >
                          <svg viewBox="0 0 24 24" className="ps-ic"><path d="M7 4h10v16l-5-4-5 4z" /></svg>
                          {on ? t.inList : t.want}
                        </button>
                      )}
                    </div>
                  )
                })}
              </div>
            </section>

            {/* You */}
            <section className="ps-page ps-page--you">
              <img className="ps-banner" src={asset('img/mock/banner.webp')} alt="" />
              <div className="ps-me">
                <img className="ps-me__avatar" src={asset('img/mock/avatar.webp')} alt="" />
                <div className="ps-me__text">
                  <b>VyKTorCorher</b>
                  <small>{t.counts}</small>
                  <span className="ps-badge">{t.early}</span>
                  <small><b>6</b> {t.followers} · <b>6</b> {t.following}</small>
                </div>
                <button
                  type="button"
                  tabIndex={-1}
                  className="ps-palette"
                  onClick={() => { const l = take(); setLive(toast({ ...l, accent: (l.accent + 1) % ACCENTS.length }, t.themeSaved)) }}
                >
                  <svg viewBox="0 0 24 24" className="ps-ic"><path d="M12 3a9 9 0 1 0 0 18c1.5 0 2-1 2-2s-1-1.5-1-2.5 1-1.5 2-1.5h2a4 4 0 0 0 4-4c0-4.4-4-8-9-8z" /><circle cx="7.5" cy="11" r="1" className="ps-dotfill" /><circle cx="10" cy="7" r="1" className="ps-dotfill" /><circle cx="15" cy="7" r="1" className="ps-dotfill" /></svg>
                </button>
              </div>
              <div className="ps-stats">
                {['130,5', '7935', '1341', '149'].map((v, k) => (
                  <span key={k} className="ps-stat"><b>{v}</b><small>{t.stats[k]}</small></span>
                ))}
                <span className="ps-stat ps-stat--wide">
                  <span><small>{t.animeMean}</small><b>66</b></span>
                  <span><small>{t.mangaMean}</small><b>85</b></span>
                </span>
                <button type="button" tabIndex={-1} className="ps-stat ps-stat--wide ps-stat--link" onClick={() => setLive(toast(take(), t.onlyInApp))}>{t.seeStats} <span>›</span></button>
              </div>
              <div className="ps-about"><b>{t.about}</b><p>{t.aboutText}</p></div>
            </section>
          </div>

          {/* Sekai Saikyou no Majo, opened from the list or the Discover banner (as in the app, Dec 2026) */}
          <section className={`ps-detail${live?.detail ? ' ps-detail--on' : ''}`}>
            <img className="ps-detail__bg" src={asset('img/mock/disc-hero.webp')} alt="" />
            <span className="ps-detail__top">
              <button type="button" tabIndex={-1} className="ps-round" aria-label={t.back} onClick={() => live && setLive({ ...live, detail: false })}>
                <svg viewBox="0 0 24 24" className="ps-ic"><path d="M20 12H5m6-6-6 6 6 6" /></svg>
              </button>
              <span className="ps-round">
                <svg viewBox="0 0 24 24" className="ps-ic"><circle cx="18" cy="5" r="2.5" /><circle cx="6" cy="12" r="2.5" /><circle cx="18" cy="19" r="2.5" /><path d="m8.2 10.8 7.6-4.4m-7.6 6.8 7.6 4.4" /></svg>
              </span>
            </span>
            <div className="ps-detail__head">
              <img src={asset('img/covers/c7.webp')} alt="" />
              <span>
                <b>Sekai Saikyou no Majo, Hajimemashita</b>
                <small>The World&apos;s Strongest Witch</small>
                <span className="ps-detail__chips"><i>TV</i><i className="blue">Releasing</i><i>71%</i></span>
              </span>
            </div>
            <p className="ps-detail__jp">世界最強の魔女、始めました · Sekai Saikyou no Majo, Hajimemashita: Watashi dake &quot;Kouryaku Site&quot; wo Mireru Sekai</p>
            <div className="ps-detail__card">
              <span className="ps-detail__status">
                <span className="ps-chip">
                  <svg viewBox="0 0 24 24" className="ps-ic"><circle cx="12" cy="12" r="9" /><path d="m10 8.5 5 3.5-5 3.5z" className="ps-dotfill" /></svg>
                  {t.watching}
                </span>
                <b key={live?.bump?.card === 0 ? live.bump.key : 'e'} className={live?.bump?.card === 0 ? 'ps-progress--bump' : undefined}>Ep. {live ? live.done[0] : HOME_CARDS[0].done}</b>
                <button type="button" tabIndex={-1} className="ps-plus ps-plus--blue" onClick={() => plus(0)}>+1</button>
              </span>
              <span className="ps-detail__actions">
                {t.actions.map((a, k) => (
                  <button type="button" tabIndex={-1} key={a} onClick={() => (k === 0 ? openScore(0) : setLive(toast(take(), t.onlyInApp)))}>
                    <svg viewBox="0 0 24 24" className="ps-ic">{ACTION_ICONS[k]}</svg>
                    {a}
                  </button>
                ))}
                <button
                  type="button"
                  tabIndex={-1}
                  className={live?.fav ? 'ps-fav ps-fav--on' : 'ps-fav'}
                  onClick={() => { const l = take(); setLive(toast({ ...l, fav: !l.fav }, l.fav ? t.favorite : t.favorited)) }}
                >
                  <svg viewBox="0 0 24 24" className="ps-ic"><path d="M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z" /></svg>
                  {live?.fav ? t.favorited : t.favorite}
                </button>
              </span>
            </div>
            <p className="ps-detail__score">you <b>{live ? live.score[0] ?? '–' : 'C+'}</b> · AniList <b>71</b></p>
            <p className="ps-detail__next">EP 12 · 23/12, 10:00</p>
            <dl className="ps-detail__info">
              <dt>Format</dt><dd>TV</dd>
              <dt>Status</dt><dd>Releasing</dd>
              <dt>Season</dt><dd>Fall 2026</dd>
              <dt>Source</dt><dd>Light novel</dd>
              <dt>Studio</dt><dd className="blue">Bridge · Aisle</dd>
            </dl>
            <span className="ps-detail__genres"><i>Action</i><i>Comedy</i><i>Fantasy</i></span>
          </section>

          <nav className="ps-nav">
            {t.tabs.map((label, i) => {
              const active = PAGE_OF_TAB[i] === page
              return (
                <button type="button" tabIndex={-1} key={label} className={`ps-tab${active ? ' ps-tab--on' : ''}`} onClick={() => tab(i)}>
                  <span ref={i === 1 ? refs.tab : undefined} className="ps-tab__icon">
                    <svg viewBox="0 0 24 24" className="ps-ic">{TAB_ICONS[i]}</svg>
                  </span>
                  {label}
                </button>
              )
            })}
          </nav>

          {live?.picker != null && (
            <div className="ps-sheet" onClick={() => setLive({ ...live, picker: null })}>
              <div className="ps-sheet__panel" onClick={(e) => e.stopPropagation()}>
                <b>{t.scoreTitle}</b>
                <span className="ps-sheet__sub">{HOME_CARDS[live.picker].title}</span>
                <span className="ps-sheet__row">
                  {SCORES.map((v) => (
                    <button type="button" tabIndex={-1} key={v} className={live.score[live.picker!] === v ? 'ps-pickv ps-pickv--on' : 'ps-pickv'} onClick={() => pick(v)}>
                      {v}
                    </button>
                  ))}
                </span>
              </div>
            </div>
          )}

          <div className={`ps-toast${toastText ? ' ps-toast--on' : ''}`} key={live?.toast?.key ?? 'toast'}>{toastText}</div>

          <div className="ps-gesture" />

          {shots.map((name, i) => (
            <img
              key={name}
              className={`ps-shot ps-shot--${shotState(i, active)}`}
              src={asset(`img/shots/${name}.webp`)}
              alt=""
              decoding="async"
            />
          ))}

          <span
            className={`ps-finger${finger && !live ? ' ps-finger--on' : ''}${tapping ? ' ps-finger--tap' : ''}${scene === SCENE.tapTab ? ' ps-finger--leave' : ''}`}
            style={finger ? { transform: `translate(${finger.x}px, ${finger.y}px)` } : undefined}
            key={tapping ? `tap-${scene}` : 'finger'}
          />
        </div>
      </div>

      {active < 0 && <p className="phone__hint">{t.tryIt}</p>}

      <div className={`phone__notif${onSchedule && active < 0 && !live ? ' phone__notif--on' : ''}`} aria-hidden="true">
        <img src={asset('img/icon.webp')} alt="" />
        <span>
          <b>Listonatha</b> <small>· {t.now}</small>
          <br />
          {t.notif}
        </span>
      </div>
    </div>
  )
}
