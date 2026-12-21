import { useEffect, useState } from 'react'
import { asset } from '../asset'
import './mimi.css'

type Pose = 'peek' | 'lying' | 'running' | 'startled'

const STARTLED_MS = 1400

/** Mimi resting on the edge of something on the page. Runs while the phone crosses; tap her and she jumps. */
export function PeekingMimi({ label, running, pose: rest = 'peek' }: { label: string; running: boolean; pose?: 'peek' | 'lying' }) {
  const [startled, setStartled] = useState(false)

  useEffect(() => {
    if (!startled) return
    const t = setTimeout(() => setStartled(false), STARTLED_MS)
    return () => clearTimeout(t)
  }, [startled])

  const pose: Pose = startled ? 'startled' : running ? 'running' : rest

  return (
    <button type="button" className={`mimi-peek mimi-peek--${pose}`} aria-label={label} onClick={() => setStartled(true)}>
      <img src={asset(`img/mimi/${pose}.webp`)} alt="" draggable={false} />
    </button>
  )
}

/** A still Mimi for decoration (lying on a block, sitting in the footer). */
export function MimiPose({ pose, className }: { pose: 'lying' | 'sitting'; className?: string }) {
  return <img className={className} src={asset(`img/mimi/${pose}.webp`)} alt="" loading="lazy" draggable={false} />
}
