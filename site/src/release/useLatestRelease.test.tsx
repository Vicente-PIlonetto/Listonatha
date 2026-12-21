import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { render, renderHook, screen, waitFor } from '@testing-library/react'
import { resetReleases, useLatestRelease, useReleases, toReleases } from './useLatestRelease'
import { DownloadButton } from '../components/DownloadButton'
import { DOWNLOAD_URL } from '../i18n/strings'

const mockFetch = (impl: () => Promise<Partial<Response>>) => vi.stubGlobal('fetch', vi.fn(impl))

beforeEach(() => {
  sessionStorage.clear()
  resetReleases()
})
afterEach(() => vi.unstubAllGlobals())

const SHA = 'a'.repeat(64)
const LIST = [
  { tag_name: 'v1.6.0-beta', draft: false, prerelease: true, published_at: '2026-12-16T00:00:00Z', body: 'beta' },
  { tag_name: 'v1.5.2', draft: false, prerelease: false, published_at: '2026-12-15T19:11:42Z', body: `- novo\n\nSHA-256: ${SHA}` },
  { tag_name: 'v1.5.1', draft: false, prerelease: false, published_at: '2026-12-10T00:00:00Z', body: '- antes' },
  { tag_name: 'v9.9.9', draft: true, prerelease: false, published_at: null, body: 'rascunho' },
]

describe('toReleases', () => {
  it('keeps only the newest beta', () => {
    const list = [
      { tag_name: 'v1.6.0-beta2', prerelease: true, body: '' },
      { tag_name: 'v1.6.0-beta1', prerelease: true, body: '' },
      { tag_name: 'v1.5.2', prerelease: false, body: '' },
    ]
    expect(toReleases(list).map((r) => r.version)).toEqual(['1.6.0-beta2', '1.5.2'])
  })

  it('drops betas older than the latest stable version', () => {
    const list = [
      { tag_name: 'v1.6.0', prerelease: false, body: '' },
      { tag_name: 'v1.6.0-beta2', prerelease: true, body: '' },
      { tag_name: 'v1.5.2', prerelease: false, body: '' },
    ]
    expect(toReleases(list).map((r) => r.version)).toEqual(['1.6.0', '1.5.2'])
  })
})

describe('useReleases', () => {
  it('lists published releases, newest first, without drafts; the current beta is marked', async () => {
    mockFetch(async () => ({ ok: true, json: async () => LIST }))
    const { result } = renderHook(() => useReleases())
    await waitFor(() => expect(result.current.status).toBe('ready'))
    expect(result.current.releases.map((r) => r.version)).toEqual(['1.6.0-beta', '1.5.2', '1.5.1'])
    expect(result.current.releases.map((r) => r.pre)).toEqual([true, false, false])
    expect(result.current.releases[1].date).toBe('2026-12-15T19:11:42Z')
  })

  it('reports an error when GitHub answers 403', async () => {
    mockFetch(async () => ({ ok: false, status: 403, json: async () => ({ message: 'rate limit' }) }))
    const { result } = renderHook(() => useReleases())
    await waitFor(() => expect(result.current.status).toBe('error'))
    expect(result.current.releases).toEqual([])
  })
})

describe('useLatestRelease', () => {
  it('gives the version without the v and the SHA-256 of the latest release', async () => {
    mockFetch(async () => ({ ok: true, json: async () => LIST }))
    const { result } = renderHook(() => useLatestRelease())
    await waitFor(() => expect(result.current.version).toBe('1.5.2'))
    expect(result.current.sha).toBe(SHA)
  })

  it('stays null when the request fails', async () => {
    mockFetch(async () => { throw new Error('offline') })
    const { result } = renderHook(() => useLatestRelease())
    await new Promise((r) => setTimeout(r, 10))
    expect(result.current.version).toBeNull()
    expect(result.current.sha).toBeNull()
  })

  it('uses the cached list without fetching again', async () => {
    mockFetch(async () => ({ ok: true, json: async () => LIST }))
    const first = renderHook(() => useLatestRelease())
    await waitFor(() => expect(first.result.current.version).toBe('1.5.2'))
    first.unmount()
    const f = vi.fn()
    vi.stubGlobal('fetch', f)
    const { result } = renderHook(() => useLatestRelease())
    expect(result.current.version).toBe('1.5.2')
    expect(f).not.toHaveBeenCalled()
  })

  it('ignores a cache in the old format', async () => {
    sessionStorage.setItem('listonatha-site-release', '1.4.0')
    mockFetch(async () => ({ ok: true, json: async () => LIST }))
    const { result } = renderHook(() => useLatestRelease())
    await waitFor(() => expect(result.current.version).toBe('1.5.2'))
  })
})

describe('DownloadButton', () => {
  it('shows no version when unknown and always links to the latest release', () => {
    render(<DownloadButton label="Baixar para Android" version={null} />)
    const link = screen.getByRole('link')
    expect(link).toHaveAttribute('href', DOWNLOAD_URL)
    expect(link.textContent).not.toMatch(/v\d/)
  })

  it('shows the version when known', () => {
    render(<DownloadButton label="Baixar para Android" version="1.5.2" />)
    expect(screen.getByRole('link')).toHaveTextContent('v1.5.2')
  })
})

describe('useLatestRelease with a beta on top', () => {
  it('points the download at the stable version, not the beta', async () => {
    mockFetch(async () => ({ ok: true, json: async () => LIST }))
    const { result } = renderHook(() => useLatestRelease())
    await waitFor(() => expect(result.current.version).toBe('1.5.2'))
  })
})
