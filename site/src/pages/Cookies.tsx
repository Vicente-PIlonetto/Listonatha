import type { PageStrings } from '../i18n/pages'
import { LegalPage } from './LegalPage'

export function Cookies({ p }: { p: PageStrings }) {
  const c = p.cookies
  return (
    <LegalPage title={c.title} lead={c.lead} updated={p.updated} sections={c.sections}>
      <div className="doc__table-wrap">
        <table className="doc__table">
          <thead>
            <tr>
              <th>{c.table.key}</th>
              <th>{c.table.where}</th>
              <th>{c.table.what}</th>
              <th>{c.table.until}</th>
            </tr>
          </thead>
          <tbody>
            {c.rows.map((r) => (
              <tr key={r.key}>
                <td data-label={c.table.key}><code>{r.key}</code></td>
                <td data-label={c.table.where}>{r.where}</td>
                <td data-label={c.table.what}>{r.what}</td>
                <td data-label={c.table.until}>{r.until}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </LegalPage>
  )
}
