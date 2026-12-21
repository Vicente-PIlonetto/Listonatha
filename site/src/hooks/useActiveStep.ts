import { useEffect, useRef, useState } from 'react'

/** Index of the last step whose vertical center is at or above `mid`; -1 when none has reached it yet. */
export function activeFromRects(rects: { top: number; bottom: number }[], mid: number): number {
  let active = -1
  rects.forEach((rect, i) => {
    if ((rect.top + rect.bottom) / 2 <= mid) active = i
  })
  return active
}

/** Tracks which of the elements marked `data-step` inside the container crosses the middle of the screen. */
export function useActiveStep<T extends HTMLElement>() {
  const ref = useRef<T>(null)
  const [active, setActive] = useState(-1)

  useEffect(() => {
    const root = ref.current
    if (!root) return
    let frame = 0
    const update = () => {
      frame = 0
      const steps = Array.from(root.querySelectorAll<HTMLElement>('[data-step]'))
      setActive(activeFromRects(steps.map((s) => s.getBoundingClientRect()), window.innerHeight * 0.7))
    }
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }
    update()
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll)
    return () => {
      window.removeEventListener('scroll', onScroll)
      window.removeEventListener('resize', onScroll)
      cancelAnimationFrame(frame)
    }
  }, [])

  return { ref, active }
}
