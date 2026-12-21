import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, renderHook } from '@testing-library/react'
import { useSceneLoop } from './useSceneLoop'

beforeEach(() => vi.useFakeTimers())
afterEach(() => vi.useRealTimers())

describe('useSceneLoop', () => {
  it('advances through the scenes and loops back to 0', () => {
    const { result } = renderHook(() => useSceneLoop([1000, 500, 800, 1200], false))
    expect(result.current).toBe(0)
    act(() => vi.advanceTimersByTime(1000))
    expect(result.current).toBe(1)
    act(() => vi.advanceTimersByTime(500))
    expect(result.current).toBe(2)
    act(() => vi.advanceTimersByTime(800))
    expect(result.current).toBe(3)
    act(() => vi.advanceTimersByTime(1200))
    expect(result.current).toBe(0)
  })

  it('stays on scene 0 when motion is reduced', () => {
    const { result } = renderHook(() => useSceneLoop([1000, 500, 800, 1200], true))
    act(() => vi.advanceTimersByTime(20000))
    expect(result.current).toBe(0)
  })

  it('goes back to 0 when reduced motion is turned on mid-loop', () => {
    const { result, rerender } = renderHook(({ r }) => useSceneLoop([1000, 500], r), { initialProps: { r: false } })
    act(() => vi.advanceTimersByTime(1000))
    expect(result.current).toBe(1)
    rerender({ r: true })
    expect(result.current).toBe(0)
  })
})
