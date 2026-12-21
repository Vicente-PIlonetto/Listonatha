import { useEffect, useState } from 'react'
import { shaOf } from './notes'

const API = 'https://api.github.com/repos/Vicente-PIlonetto/Listonatha/releases?per_page=12'
export const CACHE_KEY = 'listonatha-site-release'

export interface Release {
  version: string
  tag: string
  date: string | null
  body: string
  url: string
  /** Pre-release (beta, for testers). */
  pre: boolean
}

type Status = 'loading' | 'ready' | 'error'

interface RawRelease {
  tag_name?: unknown
  draft?: unknown
  prerelease?: unknown
  published_at?: unknown
  body?: unknown
  html_url?: unknown
}

/**
 * Published releases, newest first, without drafts. Only the newest beta is kept, and only while it is
 * newer than the latest stable version (the one being tested now); older betas are noise.
 */
export function toReleases(data: unknown): Release[] {
  if (!Array.isArray(data)) return []
  const all = (data as RawRelease[])
    .filter((r) => typeof r.tag_name === 'string' && r.draft !== true)
    .map((r) => ({
      tag: r.tag_name as string,
      version: (r.tag_name as string).replace(/^v/i, ''),
      date: typeof r.published_at === 'string' ? r.published_at : null,
      body: typeof r.body === 'string' ? r.body : '',
      url: typeof r.html_url === 'string' ? r.html_url : '',
      pre: r.prerelease === true,
    }))
  const firstStable = all.findIndex((r) => !r.pre)
  const newestBeta = all.findIndex((r) => r.pre)
  return all.filter((r, i) => !r.pre || (i === newestBeta && (firstStable < 0 || i < firstStable)))
}

function readCache(): Release[] | null {
  try {
    const raw = sessionStorage.getItem(CACHE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as { v?: number; releases?: Release[] }
    return parsed.v === 4 && Array.isArray(parsed.releases) && parsed.releases.length ? parsed.releases : null
  } catch {
    return null // includes the old cache format (a bare version string)
  }
}

// One request per page load, shared by every component that asks.
let pending: Promise<Release[]> | null = null

function load(): Promise<Release[]> {
  pending ??= fetch(API, { headers: { Accept: 'application/vnd.github+json' } })
    .then((r) => (r.ok ? r.json() : Promise.reject(new Error(`GitHub ${r.status}`))))
    .then((data) => {
      const releases = toReleases(data)
      if (!releases.length) throw new Error('no releases')
      try {
        sessionStorage.setItem(CACHE_KEY, JSON.stringify({ v: 4, releases }))
      } catch {
        /* ignore */
      }
      return releases
    })
    .catch((e) => {
      pending = null // let a later page try again
      throw e
    })
  return pending
}

/** Published releases (no drafts; only the current beta), newest first. Cached for the tab's lifetime. */
export function useReleases(): { releases: Release[]; status: Status } {
  const [state, setState] = useState<{ releases: Release[]; status: Status }>(() => {
    const c = readCache()
    return c ? { releases: c, status: 'ready' } : { releases: [], status: 'loading' }
  })
  useEffect(() => {
    if (state.status !== 'loading') return
    let alive = true
    load().then(
      (releases) => alive && setState({ releases, status: 'ready' }),
      () => alive && setState({ releases: [], status: 'error' }),
    )
    return () => {
      alive = false
    }
  }, [state.status])
  return state
}

/** Version number and SHA-256 of the latest release; null while unknown (offline, rate-limited). */
export function useLatestRelease(): { version: string | null; sha: string | null } {
  const { releases } = useReleases()
  // The download button and the hash are for the stable version, never the beta.
  const latest = releases.find((r) => !r.pre)
  return { version: latest?.version ?? null, sha: latest ? shaOf(latest.body) : null }
}

/** Tests only: forget the shared request. */
export function resetReleases() {
  pending = null
}
