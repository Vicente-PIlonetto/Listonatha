import type { PageStrings } from '../i18n/pages'
import { LegalPage } from './LegalPage'

export function Terms({ p }: { p: PageStrings }) {
  return <LegalPage title={p.terms.title} lead={p.terms.lead} updated={p.updated} sections={p.terms.sections} />
}
