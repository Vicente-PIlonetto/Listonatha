/**
 * Opens the "I want to be a tester" issue form on the Listonatha repository, with the title and the
 * usual questions filled in. No email address anywhere on the site.
 */
const ISSUES = 'https://github.com/Vicente-PIlonetto/Listonatha/issues/new'

export function testerIssueUrl(title: string, body: string): string {
  return `${ISSUES}?template=tester.yml&title=${encodeURIComponent(title)}&sobre=${encodeURIComponent(body)}`
}

export function TesterButton({ label, subject, body }: { label: string; subject: string; body: string }) {
  return (
    <a className="tester-btn" href={testerIssueUrl(subject, body)} target="_blank" rel="noopener noreferrer">
      <svg viewBox="0 0 24 24" aria-hidden="true" width="20" height="20">
        <path d="M5 4.5h14v15H5zM8.5 9h7M8.5 12.5h7M8.5 16h4" fill="none" stroke="currentColor" strokeWidth="1.9" strokeLinejoin="round" strokeLinecap="round" />
      </svg>
      {label}
    </a>
  )
}
