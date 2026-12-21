import type { Lang } from '../i18n/lang'
import type { Strings } from '../i18n/strings'
import type { PageStrings } from '../i18n/pages'
import { DOWNLOAD_URL, REPO_URL } from '../i18n/strings'
import { APP_TERMS_EN, APP_TERMS_PT, FEEDBACK_URL, ISSUES_URL } from '../i18n/pages'
import { asset } from '../asset'
import { MimiPose } from '../mimi/Mimi'
import { Link, PATHS } from '../router/router'

export function Footer({ t, p, lang }: { t: Strings; p: PageStrings; lang: Lang }) {
  const f = t.footer
  return (
    <footer className="foot">
      <div className="wrap foot__grid">
        <div className="foot__brand">
          <img src={asset('img/icon.webp')} alt="" width="32" height="32" />
          <div>
            <b>Listonatha</b>
            <p>{t.hero.requirements}</p>
          </div>
        </div>
        <nav className="foot__col" aria-label={p.footer.product}>
          <h2>{p.footer.product}</h2>
          <Link to="/#guia">{p.nav.guide}</Link>
          <Link to="/#instalar">{p.nav.install}</Link>
          <Link to="/#duvidas">{p.nav.faq}</Link>
          <Link to={PATHS.changes}>{p.nav.changes}</Link>
          <a href={DOWNLOAD_URL} rel="noopener">{t.hero.download}</a>
        </nav>
        <nav className="foot__col" aria-label={p.footer.project}>
          <h2>{p.footer.project}</h2>
          <Link to={PATHS.about}>{p.nav.about}</Link>
          <a href={REPO_URL} rel="noopener">{f.github}</a>
          <a href={FEEDBACK_URL} rel="noopener">{p.footer.feedback}</a>
          <a href={ISSUES_URL} rel="noopener">{p.footer.issues}</a>
          <Link to={PATHS.supporters}>{p.nav.supporters}</Link>
        </nav>
        <nav className="foot__col" aria-label={p.footer.legal}>
          <h2>{p.footer.legal}</h2>
          <Link to={PATHS.terms}>{p.nav.terms}</Link>
          <Link to={PATHS.cookies}>{p.nav.cookies}</Link>
          <a href={lang === 'pt' ? APP_TERMS_PT : APP_TERMS_EN} rel="noopener">{p.footer.appTerms}</a>
          <a href={`${REPO_URL}/blob/main/LICENSE`} rel="noopener">{f.license}</a>
        </nav>
      </div>
      <div className="wrap foot__bottom">
        <p className="foot__note">{f.disclaimer}</p>
        <MimiPose pose="sitting" className="foot__mimi" />
      </div>
    </footer>
  )
}
