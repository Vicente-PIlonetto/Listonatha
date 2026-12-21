import { act, render, screen } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { CatLoader } from './CatLoader'

describe('CatLoader', () => {
  afterEach(() => vi.useRealTimers())

  it('announces the wait and blinks', () => {
    vi.useFakeTimers()
    const { container } = render(<CatLoader label="Carregando" />)
    expect(screen.getByRole('status')).toHaveTextContent('Carregando')
    const img = () => container.querySelector('img')!.getAttribute('src')
    expect(img()).toMatch(/open\.png$/)
    act(() => { vi.advanceTimersByTime(1100) })
    expect(img()).toMatch(/closed\.png$/)
    act(() => { vi.advanceTimersByTime(130) })
    expect(img()).toMatch(/open\.png$/)
  })
})
