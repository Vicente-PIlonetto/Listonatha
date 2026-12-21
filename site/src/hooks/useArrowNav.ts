import { useEffect } from 'react'

const NEAR = 6
const HEADER = 60

/** The scroll position after `current` in direction `dir`, or null at the end. */
export function pickTarget(stops: number[], current: number, dir: 1 | -1): number | null {
  const sorted = [...stops].sort((a, b) => a - b)
  if (dir === 1) return sorted.find((s) => s > current + NEAR) ?? null
  return [...sorted].reverse().find((s) => s < current - NEAR) ?? null
}

/** 1 for ↓/→, -1 for ↑/←, 0 for anything else (including arrows with a modifier, which belong to the browser). */
export function keyDirection(e: KeyboardEvent): 1 | -1 | 0 {
  if (e.altKey || e.ctrlKey || e.metaKey || e.shiftKey) return 0
  if (e.key === 'ArrowDown' || e.key === 'ArrowRight') return 1
  if (e.key === 'ArrowUp' || e.key === 'ArrowLeft') return -1
  return 0
}

function typing(el: Element | null): boolean {
  if (!(el instanceof HTMLElement)) return false
  return el.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(el.tagName)
}

/**
 * Where each `[data-nav]` element should sit. Guide steps (`data-nav="step"`) on wide screens are placed
 * where the pinned stage shows them (their middle just past 70% of the window); everything else goes
 * to the top, under the header.
 */
function stops(wide: boolean): number[] {
  const y = window.scrollY
  const h = window.innerHeight
  return [...document.querySelectorAll<HTMLElement>('[data-nav]')].map((el) => {
    const r = el.getBoundingClientRect()
    if (el.dataset.nav === 'top') return 0
    if (el.dataset.nav === 'step' && wide) return Math.round(y + r.top + r.height / 2 - h * 0.7 + 2)
    const margin = el.dataset.nav === 'step' ? 110 : HEADER
    return Math.max(0, Math.round(y + r.top - margin))
  })
}

/** Arrow keys walk the page part by part: intro, each guide step, the rest of the sections. */
export function useArrowNav(enabled: boolean) {
  useEffect(() => {
    if (!enabled) return
    // While a smooth scroll is still running, count from where it is heading, so quick presses add up.
    let heading: number | null = null
    let until = 0
    const onKey = (e: KeyboardEvent) => {
      const dir = keyDirection(e)
      if (!dir || e.defaultPrevented || typing(document.activeElement)) return
      if (document.body.classList.contains('menu-open')) return
      const wide = window.matchMedia('(min-width: 961px)').matches
      const from = heading !== null && performance.now() < until ? heading : window.scrollY
      const max = document.documentElement.scrollHeight - window.innerHeight
      let to = pickTarget(stops(wide), from, dir)
      if (to === null) to = dir === 1 ? max : 0
      to = Math.min(Math.max(to, 0), max)
      if (Math.abs(to - from) <= NEAR) return
      e.preventDefault()
      const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
      heading = to
      until = performance.now() + 700
      window.scrollTo({ top: to, behavior: reduced ? 'auto' : 'smooth' })
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [enabled])
}
