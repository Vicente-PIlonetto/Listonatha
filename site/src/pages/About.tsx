import type { PageStrings } from '../i18n/pages'
import { FEEDBACK_URL, ISSUES_URL } from '../i18n/pages'
import type { Strings } from '../i18n/strings'
import { REPO_URL } from '../i18n/strings'
import { MimiPose } from '../mimi/Mimi'
import { LegalPage } from './LegalPage'
import { Link, PATHS } from '../router/router'

export function About({ p, t }: { p: PageStrings; t: Strings }) {
  return (
    <LegalPage title={p.about.title} lead={p.about.lead} sections={p.about.sections}>
      <div className="doc__card">
        <MimiPose pose="sitting" className="doc__mimi" />
        <div className="doc__links">
          <a href={REPO_URL} rel="noopener">{t.footer.github}</a>
          <a href={FEEDBACK_URL} rel="noopener">{p.footer.feedback}</a>
          <a href={ISSUES_URL} rel="noopener">{p.footer.issues}</a>
          <Link to={PATHS.supporters}>{p.nav.supporters}</Link>
        </div>
      </div>
    </LegalPage>
  )
}
