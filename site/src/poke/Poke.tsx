import { useEffect, useRef, useState } from 'react'
import { asset } from '../asset'
import { useReducedMotion } from '../hooks/useReducedMotion'
import './poke.css'

if (typeof Image !== 'undefined') {
  for (const f of ['sleepy', 'stretch', 'yawn', 'sit', 'trophy']) new Image().src = asset(`img/poke/${f}.png`)
}

export type PokeFrame = 'sleepy' | 'stretch' | 'yawn' | 'sit' | 'trophy' | 'wink'

/** Poke waking up: lying, stretching, a yawn, then sitting up with a smile (the app intro's poses). */
export const WAKE_UP: [PokeFrame, number][] = [
  ['sleepy', 700],
  ['stretch', 450],
  ['yawn', 700],
  ['stretch', 300],
  ['sit', 0],
]

interface Props {
  /** Frames and how long each stays; the last one stays on screen. */
  sequence?: [PokeFrame, number][]
  /** Start only once Poke is on screen. */
  whenVisible?: boolean
  size?: number
  className?: string
}

/**
 * Poke, the #1 supporter's white cat, in the app's pixel art. Decoration only.
 * With reduced motion she just sits there.
 */
export function Poke({ sequence = WAKE_UP, whenVisible, size = 96, className }: Props) {
  const reduced = useReducedMotion()
  const ref = useRef<HTMLImageElement>(null)
  const [step, setStep] = useState(0)
  const [go, setGo] = useState(!whenVisible)

  useEffect(() => {
    if (go || !ref.current) return
    if (typeof IntersectionObserver === 'undefined') {
      const timer = setTimeout(() => setGo(true), 0)
      return () => clearTimeout(timer)
    }
    const io = new IntersectionObserver(([e]) => {
      if (e.isIntersecting) {
        setGo(true)
        io.disconnect()
      }
    }, { threshold: 0.6 })
    io.observe(ref.current)
    return () => io.disconnect()
  }, [go])

  useEffect(() => {
    if (!go || reduced || step >= sequence.length - 1) return
    const timer = setTimeout(() => setStep((s) => s + 1), sequence[step][1])
    return () => clearTimeout(timer)
  }, [go, reduced, step, sequence])

  const frame = reduced ? sequence[sequence.length - 1][0] : sequence[step][0]
  return (
    <img
      ref={ref}
      className={className ? `poke ${className}` : 'poke'}
      src={asset(`img/poke/${frame}.png`)}
      width={size}
      height={size}
      alt=""
      aria-hidden="true"
      draggable={false}
    />
  )
}
