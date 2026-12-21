import { useEffect, useRef, useState } from 'react'
import { asset } from '../asset'
import { useReducedMotion } from '../hooks/useReducedMotion'
import './ichigo.css'

/** Frames in img/ichigo/shikai.webp (one row, from the app's Shikai opening). */
export const ICHIGO_FRAMES = 36
const FRAME_MS = 1000 / 12

/**
 * Ichigo from the Bleach theme, drawing his sword like in the app's Shikai opening.
 * Plays once when he comes into view and stops sword out; a tap plays it again. Decoration only.
 * With reduced motion he just stands there.
 */
export function Ichigo({ size = 96, className }: { size?: number; className?: string }) {
  const reduced = useReducedMotion()
  const ref = useRef<HTMLSpanElement>(null)
  const [frame, setFrame] = useState(0)
  const [run, setRun] = useState(0)

  useEffect(() => {
    if (!ref.current || typeof IntersectionObserver === 'undefined') return
    const io = new IntersectionObserver(([e]) => {
      if (e.isIntersecting) {
        setRun((r) => r || 1)
        io.disconnect()
      }
    }, { threshold: 0.6 })
    io.observe(ref.current)
    return () => io.disconnect()
  }, [])

  useEffect(() => {
    if (!run || reduced) return
    let f = 0
    setFrame(0)
    const timer = setInterval(() => {
      f += 1
      if (f >= ICHIGO_FRAMES) return clearInterval(timer)
      setFrame(f)
    }, FRAME_MS)
    return () => clearInterval(timer)
  }, [run, reduced])

  return (
    <span
      ref={ref}
      className={className ? `ichigo ${className}` : 'ichigo'}
      aria-hidden="true"
      onClick={() => setRun((r) => r + 1)}
      style={{
        width: size,
        height: size,
        backgroundImage: `url(${asset('img/ichigo/shikai.webp')})`,
        backgroundSize: `${size * ICHIGO_FRAMES}px ${size}px`,
        backgroundPosition: `${-frame * size}px 0`,
      }}
    />
  )
}
