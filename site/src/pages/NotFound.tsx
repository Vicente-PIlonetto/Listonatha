import type { PageStrings } from '../i18n/pages'
import { asset } from '../asset'
import { Link } from '../router/router'

export function NotFound({ p }: { p: PageStrings }) {
  return (
    <section className="nf wrap">
      <img className="nf__mimi" src={asset('img/mimi/startled.webp')} alt="" width="200" height="257" />
      <p className="nf__code">404</p>
      <h1>{p.notFound.title}</h1>
      <p className="nf__text">{p.notFound.text}</p>
      <div className="nf__actions">
        <Link className="dl" to="/">{p.notFound.home}</Link>
        <Link className="nf__link" to="/#guia">{p.notFound.guide}</Link>
      </div>
    </section>
  )
}
