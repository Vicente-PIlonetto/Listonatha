import type { Feature, Strings } from '../i18n/strings'
import { GuideText } from './GuideText'

interface Props {
  f: Feature
  index?: number
  t: Strings
  /** Heading level: h3 in the page flow, a plain div copy in the pinned panel. */
  as?: 'h3' | 'div'
  className?: string
}

/** One block of the usage guide: number, icon, title, description and "How to use" steps. */
export function GuideCard({ f, t, as: Title = 'h3', className = '' }: Props) {
  return (
    <div className={`guide ${className}`}>
      <Title className="guide__title">{f.title}</Title>
      <p>{f.text}</p>
      <div className="guide__how">
        <div className="guide__how-label">{t.guide.howTo}</div>
        <ol>
          {f.howTo.map((h) => (
            <li key={h}>
              <GuideText text={h} />
            </li>
          ))}
        </ol>
      </div>
    </div>
  )
}
