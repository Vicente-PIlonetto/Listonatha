import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from './App'
import { resetReleases } from './release/useLatestRelease'
import { resetSelos } from './release/selos'

beforeEach(() => {
  localStorage.clear()
  sessionStorage.clear()
  resetReleases()
  resetSelos()
  vi.stubGlobal('fetch', vi.fn(async () => ({ ok: false, status: 403, json: async () => ({}) })))
  vi.spyOn(navigator, 'language', 'get').mockReturnValue('pt-BR')
  vi.spyOn(navigator, 'languages', 'get').mockReturnValue(['pt-BR'])
  window.history.replaceState(null, '', '/')
})

describe('pages', () => {
  it('shows a custom 404 for unknown addresses', () => {
    window.history.replaceState(null, '', '/nao-existe')
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Página não encontrada')
    expect(screen.getByRole('link', { name: 'Voltar ao início' })).toHaveAttribute('href', '/')
  })

  it('opens About us from the header without reloading', async () => {
    render(<App />)
    await userEvent.click(screen.getAllByRole('link', { name: 'Sobre nós' })[0])
    expect(window.location.pathname).toBe('/sobre')
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Sobre nós')
    const photo = screen.getByRole('img', { name: 'Foto de Vicente Pilonetto' })
    expect(photo).toHaveAttribute('src', 'https://github.com/Vicente-PIlonetto.png?size=192')
    expect(photo.closest('a')).toHaveAttribute('href', 'https://github.com/Vicente-PIlonetto')
  })

  it('has cookie and terms pages', () => {
    window.history.replaceState(null, '', '/cookies')
    const { unmount } = render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Cookies e armazenamento')
    expect(screen.getByText('listonatha-site-notice')).toBeInTheDocument()
    unmount()
    window.history.replaceState(null, '', '/termos')
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Termos de uso do site')
  })
})

describe('cookie notice', () => {
  it('appears once and stays closed after Entendi', async () => {
    const { unmount } = render(<App />)
    await userEvent.click(screen.getByRole('button', { name: 'Entendi' }))
    expect(screen.queryByRole('button', { name: 'Entendi' })).toBeNull()
    unmount()
    render(<App />)
    expect(screen.queryByRole('button', { name: 'Entendi' })).toBeNull()
  })
})

describe('menu', () => {
  it('opens and closes the navigation menu', async () => {
    render(<App />)
    const toggle = screen.getByRole('button', { name: 'Abrir menu' })
    expect(toggle).toHaveAttribute('aria-expanded', 'false')
    await userEvent.click(toggle)
    expect(screen.getByRole('button', { name: 'Fechar menu' })).toHaveAttribute('aria-expanded', 'true')
  })
})

describe('arrow keys', () => {
  it('scroll to the next part of the home page', async () => {
    const scrollTo = vi.fn()
    vi.stubGlobal('scrollTo', scrollTo)
    render(<App />)
    await userEvent.keyboard('{ArrowDown}')
    expect(scrollTo).toHaveBeenCalled()
  })

  it('leave the page alone while typing or with a modifier', async () => {
    const scrollTo = vi.fn()
    vi.stubGlobal('scrollTo', scrollTo)
    render(<App />)
    await userEvent.keyboard('{Control>}{ArrowDown}{/Control}')
    expect(scrollTo).not.toHaveBeenCalled()
  })
})

const RELEASES = [
  {
    tag_name: 'v1.5.2',
    draft: false,
    prerelease: false,
    published_at: '2026-12-15T19:11:42Z',
    html_url: 'https://github.com/x/y/releases/tag/v1.5.2',
    body: `<!-- lang:pt-BR -->\n**Novidades**\n- Atividades viraram conversa.\n\n<!-- lang:en -->\n**What's new**\n- Activities are a conversation.\n\nSHA-256: ${'b'.repeat(64)}`,
  },
  { tag_name: 'v1.5.1', draft: false, prerelease: false, published_at: '2026-12-10T00:00:00Z', html_url: 'https://github.com/x/y/releases/tag/v1.5.1', body: '- Correção antiga.' },
]
const withReleases = () => vi.stubGlobal('fetch', vi.fn(async () => ({ ok: true, json: async () => RELEASES })))

describe('what is new', () => {
  it('lists each version with its notes in the page language', async () => {
    withReleases()
    window.history.replaceState(null, '', '/novidades')
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Novidades')
    expect(await screen.findByRole('heading', { level: 2, name: /v1\.5\.2/ })).toBeInTheDocument()
    expect(screen.getByText('Atividades viraram conversa.')).toBeInTheDocument()
    expect(screen.queryByText('Activities are a conversation.')).toBeNull()
    expect(screen.getByText('Correção antiga.')).toBeInTheDocument()
    expect(screen.getByText('Mais recente')).toBeInTheDocument()
  })

  it('points to GitHub when the versions cannot be loaded', async () => {
    window.history.replaceState(null, '', '/novidades')
    render(<App />)
    expect(await screen.findByText(/Não deu para carregar as versões/)).toBeInTheDocument()
  })
})

describe('home additions', () => {
  it('answers common questions and links the suggestions form', () => {
    render(<App />)
    expect(screen.getByRole('heading', { level: 2, name: 'Dúvidas frequentes' })).toBeInTheDocument()
    expect(screen.getByText('Minha senha passa pelo app?')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Abrir o formulário de sugestões e erros' })).toHaveAttribute('href', expect.stringContaining('forms.gle/ZzUGQDPEDN75rBNh7'))
    expect(screen.getByRole('link', { name: 'Sugestões e erros' })).toHaveAttribute('href', expect.stringContaining('forms.gle/ZzUGQDPEDN75rBNh7'))
  })

  it('shows the SHA-256 of the latest version next to the install steps', async () => {
    withReleases()
    render(<App />)
    expect(await screen.findByText('b'.repeat(64))).toBeInTheDocument()
    expect(screen.getByText(/SHA-256 da v1\.5\.2/)).toBeInTheDocument()
  })
})

describe('supporters', () => {
  const selos = (apoiador: string[]) =>
    vi.stubGlobal('fetch', vi.fn(async (url: string) =>
      String(url).includes('selos.json')
        ? { ok: true, json: async () => ({ apoiador, early_adopter: ['clips1806', 'RatoAquatico'] }) }
        : { ok: false, status: 403, json: async () => ({}) }))

  it('lists supporters with a heart and early adopters, linking to their AniList profiles', async () => {
    selos(['Amiga'])
    window.history.replaceState(null, '', '/apoiadores')
    render(<App />)
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent('Apoiadores')
    const link = await screen.findByRole('link', { name: /Amiga/ })
    expect(link).toHaveAttribute('href', 'https://anilist.co/user/Amiga')
    expect(link.querySelector('.heart')).not.toBeNull()
    expect(screen.getByRole('link', { name: /RatoAquatico/ })).toHaveAttribute('href', 'https://anilist.co/user/RatoAquatico')
  })

  it('sends new supporters to the supporters form', () => {
    window.history.replaceState(null, '', '/apoiadores')
    render(<App />)
    expect(screen.getByRole('link', { name: /Depois de apoiar/ })).toHaveAttribute(
      'href',
      'https://forms.gle/LNLL8Te9pQR85Nby9',
    )
  })

  it('invites the first supporter when the list is empty', async () => {
    selos([])
    window.history.replaceState(null, '', '/apoiadores')
    render(<App />)
    expect(await screen.findByText(/Ainda não tem ninguém aqui/)).toBeInTheDocument()
  })

  it('copies the Pix code', async () => {
    const user = userEvent.setup()
    const writeText = vi.spyOn(navigator.clipboard, 'writeText').mockResolvedValue()
    window.history.replaceState(null, '', '/apoiadores')
    render(<App />)
    await user.click(screen.getByRole('button', { name: 'Copiar código Pix' }))
    expect(writeText).toHaveBeenCalledWith(expect.stringContaining('br.gov.bcb.pix'))
    expect(await screen.findByText('Copiado!')).toBeInTheDocument()
  })
})
