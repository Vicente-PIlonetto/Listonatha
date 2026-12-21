import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, fireEvent, render, screen } from '@testing-library/react'
import { PeekingMimi } from './Mimi'

beforeEach(() => vi.useFakeTimers())
afterEach(() => vi.useRealTimers())

const pose = () => screen.getByRole('button').querySelector('img')?.getAttribute('src') ?? ''

describe('PeekingMimi', () => {
  it('peeks by default', () => {
    render(<PeekingMimi label="Mimi" running={false} />)
    expect(pose()).toContain('mimi/peek.webp')
  })

  it('runs while the phone is crossing', () => {
    render(<PeekingMimi label="Mimi" running />)
    expect(pose()).toContain('mimi/running.webp')
  })

  it('gets startled when tapped, then goes back to peeking', () => {
    render(<PeekingMimi label="Mimi" running={false} />)
    fireEvent.click(screen.getByRole('button', { name: 'Mimi' }))
    expect(pose()).toContain('mimi/startled.webp')
    act(() => vi.advanceTimersByTime(1500))
    expect(pose()).toContain('mimi/peek.webp')
  })
})
