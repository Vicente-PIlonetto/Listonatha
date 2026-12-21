import { useEffect, useState } from 'react'

/** Index of the current scene; advances after each duration and loops. Frozen at 0 when `reduced`. */
export function useSceneLoop(durationsMs: number[], reduced: boolean): number {
  const [scene, setScene] = useState(0)
  const key = durationsMs.join(',')

  useEffect(() => {
    if (reduced) return
    const t = setTimeout(() => setScene((s) => (s + 1) % durationsMs.length), durationsMs[scene] ?? 1000)
    return () => clearTimeout(t)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [scene, reduced, key])

  return reduced ? 0 : scene
}
