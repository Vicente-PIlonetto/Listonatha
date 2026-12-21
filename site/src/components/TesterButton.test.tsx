import { describe, expect, it } from 'vitest'
import { render, screen } from '@testing-library/react'
import { TesterButton, testerIssueUrl } from './TesterButton'

describe('TesterButton', () => {
  it('opens the tester issue form with the title filled in', () => {
    const url = testerIssueUrl('Quero ser tester', 'Usuário: x')
    expect(url).toBe('https://github.com/Vicente-PIlonetto/Listonatha/issues/new?template=tester.yml&title=Quero%20ser%20tester&sobre=Usu%C3%A1rio%3A%20x')
  })

  it('has no email address in the page', () => {
    const { container } = render(<TesterButton label="Quero ser tester" subject="s" body="b" />)
    expect(screen.getByRole('link', { name: 'Quero ser tester' })).toHaveAttribute('href', expect.stringContaining('template=tester.yml'))
    expect(container.innerHTML).not.toContain('@')
    expect(container.innerHTML).not.toContain('mailto')
  })
})
