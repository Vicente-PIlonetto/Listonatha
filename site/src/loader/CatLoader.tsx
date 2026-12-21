import { useEffect, useState } from 'react'
import { asset } from '../asset'
import { useReducedMotion } from '../hooks/useReducedMotion'
import './loader.css'

/**
 * The app's loader: the pixel cat head blinking. Like in the app, it blinks faster the longer the wait.
 * With reduced motion it stays still.
 */
export function CatLoader({ label, size = 40 }: { label: string; size?: number }) {
  return (
    <span className="cat-loader" role="status">
      <BlinkingCat size={size} />
      <span className="cat-loader__label">{label}</span>
    </span>
  )
}

/** Just the blinking cat, as decoration (hidden from screen readers). */
export function BlinkingCat({ size = 40, className }: { size?: number; className?: string }) {
  const reduced = useReducedMotion()
  const [shut, setShut] = useState(false)
  useEffect(() => {
    if (reduced) return
    const start = Date.now()
    let timer: ReturnType<typeof setTimeout>
    const next = () => {
      const waited = Date.now() - start
      timer = setTimeout(() => {
        setShut(true)
        timer = setTimeout(() => {
          setShut(false)
          next()
        }, 130)
      }, waited < 2500 ? 1100 : waited < 6000 ? 650 : 380)
    }
    next()
    return () => clearTimeout(timer)
  }, [reduced])
  return (
    <img
      className={className ? `cat-blink ${className}` : 'cat-blink'}
      src={asset(`img/loader/${shut ? 'closed' : 'open'}.png`)}
      width={size} height={size} alt="" aria-hidden="true" draggable={false}
    />
  )
}
