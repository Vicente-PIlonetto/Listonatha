import { useEffect, useState } from 'react'

/** The same file the app reads for its badges. */
export const SELOS_URL = 'https://raw.githubusercontent.com/Vicente-PIlonetto/Listonatha/main/selos.json'
export const SELOS_KEY = 'listonatha-site-selos'

export interface Selos {
  supporters: string[]
  early: string[]
}

const names = (v: unknown): string[] => (Array.isArray(v) ? v.filter((x): x is string => typeof x === 'string' && x.trim() !== '') : [])

/** Supporters and early adopters from selos.json; null when it is not a JSON object (an error page, say). */
export function parseSelos(data: unknown): Selos | null {
  if (!data || typeof data !== 'object' || Array.isArray(data)) return null
  const d = data as Record<string, unknown>
  return { supporters: names(d.apoiador), early: names(d.early_adopter) }
}

function readCache(): Selos | null {
  try {
    const raw = sessionStorage.getItem(SELOS_KEY)
    return raw ? parseSelos(JSON.parse(raw)) : null
  } catch {
    return null
  }
}

let pending: Promise<Selos> | null = null

function load(): Promise<Selos> {
  pending ??= fetch(SELOS_URL)
    .then((r) => (r.ok ? r.json() : Promise.reject(new Error(`selos ${r.status}`))))
    .then((data) => {
      const s = parseSelos(data)
      if (!s) throw new Error('selos: not an object')
      try {
        sessionStorage.setItem(SELOS_KEY, JSON.stringify({ apoiador: s.supporters, early_adopter: s.early }))
      } catch {
        /* ignore */
      }
      return s
    })
    .catch((e) => {
      pending = null
      throw e
    })
  return pending
}

/** Tests only. */
export function resetSelos() {
  pending = null
}

export function useSelos(): { selos: Selos | null; status: 'loading' | 'ready' | 'error' } {
  const [state, setState] = useState<{ selos: Selos | null; status: 'loading' | 'ready' | 'error' }>(() => {
    const c = readCache()
    return c ? { selos: c, status: 'ready' } : { selos: null, status: 'loading' }
  })
  useEffect(() => {
    if (state.status !== 'loading') return
    let alive = true
    load().then(
      (selos) => alive && setState({ selos, status: 'ready' }),
      () => alive && setState({ selos: null, status: 'error' }),
    )
    return () => {
      alive = false
    }
  }, [state.status])
  return state
}
