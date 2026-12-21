import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import App from './App'
import { resetReleases } from './release/useLatestRelease'
import { resetSelos } from './release/selos'
import { DOWNLOAD_URL } from './i18n/strings'

beforeEach(() => {
  localStorage.clear()
  sessionStorage.clear()
  resetReleases()
  resetSelos()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 403, json: async () => ({}) })))
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('pt-BR')
  vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['pt-BR'])
})

describe('App', () => {
  it('renders in Portuguese for a pt-BR browser', () => {
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Sua lista do AniList, no bolso.')
  })

  it('follows an English browser and has no language button', () => {
    vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['en-US'])
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Your AniList list, in your pocket.')
    expect(document.documentElement.lang).toBe('en')
    expect(screen.queryByRole('button', { name: /english|português/i })).toBeNull()
  })

  it('points every download link to the latest release', () => {
    render(<App />)
    const links = screen.getAllByRole('link').filter((a) => /baixar/i.test(a.textContent ?? ''))
    expect(links.length).toBeGreaterThanOrEqual(2)
    links.forEach((a) => expect(a).toHaveAttribute('href', DOWNLOAD_URL))
  })

  it('shows all six features', () => {
    render(<App />)
    expect(screen.getAllByRole('heading', { level: 3 }).length).toBeGreaterThanOrEqual(6)
  })
})
