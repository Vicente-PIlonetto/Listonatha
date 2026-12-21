import type { PageStrings } from '../i18n/pages'
import { GuideText } from '../components/GuideText'

export function Faq({ p }: { p: PageStrings }) {
  return (
    <section className="faq" id="duvidas" data-nav="section">
      <div className="wrap">
        <h2>{p.faq.title}</h2>
        <div className="faq__list">
          {p.faq.items.map((item) => (
            <details key={item.q} className="faq__item">
              <summary>{item.q}</summary>
              {item.a.map((para) => (
                <p key={para}>
                  <GuideText text={para} />
                </p>
              ))}
              {item.link && (
                <p>
                  <a href={item.link.href} rel="noopener">{item.link.label}</a>
                </p>
              )}
            </details>
          ))}
        </div>
      </div>
    </section>
  )
}
