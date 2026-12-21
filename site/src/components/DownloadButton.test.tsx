import { afterEach, describe, expect, it, vi } from 'vitest'
import { fireEvent, render, screen } from '@testing-library/react'
import { DownloadButton, QrText } from './DownloadButton'
import { strings } from '../i18n/strings'

const ui = () =>
  render(
    <QrText.Provider value={strings.pt.qr}>
      <DownloadButton label="Baixar para Android" version="1.5.2" />
    </QrText.Provider>,
  )

afterEach(() => vi.restoreAllMocks())

describe('DownloadButton', () => {
  it('shows a code to scan when the visitor is not on an Android phone', () => {
    vi.spyOn(navigator, 'userAgent', 'get').mockReturnValue('Mozilla/5.0 (X11; Linux x86_64)')
    ui()
    fireEvent.click(screen.getByRole('link', { name: /Baixar para Android/ }))
    expect(screen.getByText('Baixe no celular')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Baixar neste computador mesmo' })).toHaveAttribute('href', expect.stringContaining('/releases/latest'))
  })

  it('downloads straight away on Android', () => {
    vi.spyOn(navigator, 'userAgent', 'get').mockReturnValue('Mozilla/5.0 (Linux; Android 14; Redmi)')
    ui()
    fireEvent.click(screen.getByRole('link', { name: /Baixar para Android/ }))
    expect(screen.queryByText('Baixe no celular')).toBeNull()
  })
})
