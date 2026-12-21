import type { Strings } from '../i18n/strings'

export function More({ t }: { t: Strings }) {
  return (
    <section className="more" data-nav="section">
      <div className="wrap">
        <h2>{t.more.title}</h2>
        <dl className="more__list">
          {t.more.items.map((m) => (
            <div key={m.icon}>
              <dt>{m.title}</dt>
              <dd>{m.text}</dd>
            </div>
          ))}
        </dl>
      </div>
    </section>
  )
}
