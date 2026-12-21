import { describe, expect, it } from 'vitest'
import { render } from '@testing-library/react'
import { GuideText, splitPaths } from './GuideText'

describe('splitPaths', () => {
  it('marks the parts between asterisks as app paths', () => {
    expect(splitPaths('Em *Você > Personalizar*.')).toEqual([
      { text: 'Em ', path: false },
      { text: 'Você > Personalizar', path: true },
      { text: '.', path: false },
    ])
  })
  it('leaves plain text alone', () => {
    expect(splitPaths('Toque na Mimi.')).toEqual([{ text: 'Toque na Mimi.', path: false }])
  })
})

describe('GuideText', () => {
  it('renders paths as kbd-like spans', () => {
    const { container } = render(<GuideText text="Toque em *+1* na capa." />)
    expect(container.querySelector('.path')?.textContent).toBe('+1')
  })
})
