import type { PageStrings } from '../i18n/pages'
import { FEEDBACK_URL, ISSUES_URL } from '../i18n/pages'
import type { Strings } from '../i18n/strings'
import { REPO_URL } from '../i18n/strings'
import { MimiPose } from '../mimi/Mimi'
import { LegalPage } from './LegalPage'
import { Link, PATHS } from '../router/router'

const DEV_NAME = 'Vicente Pilonetto'
const DEV_URL = 'https://github.com/Vicente-PIlonetto'
/** The GitHub profile photo, so it changes when the profile photo changes. */
const DEV_PHOTO = `${DEV_URL}.png?size=192`

export function About({ p, t }: { p: PageStrings; t: Strings }) {
  return (
    <LegalPage title={p.about.title} lead={p.about.lead} sections={p.about.sections}>
      <a className="doc__author" href={DEV_URL} rel="noopener">
        <img src={DEV_PHOTO} alt={p.about.author.photoAlt} width={88} height={88} loading="lazy" decoding="async" />
        <span className="doc__author-text">
          <b>{DEV_NAME}</b>
          <span>{p.about.author.role}</span>
          <span className="doc__author-link">{p.about.author.github}</span>
        </span>
      </a>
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
