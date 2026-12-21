import { describe, expect, it } from 'vitest'
import { render } from '@testing-library/react'
import { Phone } from './Phone'
import { strings } from '../i18n/strings'

const shots = ['inicio', 'agenda']

describe('Phone', () => {
  it('shows the animated demo when no screen is chosen', () => {
    const { container } = render(<Phone t={strings.pt.phone} shots={shots} active={-1} />)
    expect(container.querySelector('.ps-shot--on')).toBeNull()
  })

  it('shows the chosen screenshot over the demo', () => {
    const { container } = render(<Phone t={strings.pt.phone} shots={shots} active={1} />)
    const on = container.querySelector('.ps-shot--on')
    expect(on).not.toBeNull()
    expect(on?.getAttribute('src')).toContain('shots/agenda.webp')
  })
})

describe('Phone, interactive', () => {
  it('+1 bumps the progress and a score can be picked', async () => {
    const { fireEvent, screen: s } = await import('@testing-library/react')
    const { container } = render(<Phone t={strings.pt.phone} />)
    const takopii = container.querySelectorAll('.ps-card')[1]
    fireEvent.click(takopii.querySelector('.ps-plus')!)
    expect(takopii.querySelector('.ps-progress')?.textContent).toBe('2/6')
    fireEvent.click(takopii.querySelector('.ps-score')!)
    fireEvent.click(s.getByText('A+'))
    expect(container.querySelectorAll('.ps-card')[1].querySelector('.ps-score')?.textContent).toBe('A+')
    expect(container.querySelector('.ps-toast')?.textContent).toBe('Nota salva · A+')
  })

  it('switches to the schedule and changes the list view', async () => {
    const { fireEvent } = await import('@testing-library/react')
    const { container } = render(<Phone t={strings.pt.phone} />)
    fireEvent.click(container.querySelectorAll('.ps-tab')[1])
    expect(container.querySelector('.ps-track--schedule')).not.toBeNull()
    fireEvent.click(container.querySelector('.ps-iconbtn')!)
    fireEvent.click([...container.querySelectorAll('.ps-pickv')].find((b) => b.textContent === 'Lista')!)
    expect(container.querySelector('.ps-grid--1')).not.toBeNull()
  })
})
