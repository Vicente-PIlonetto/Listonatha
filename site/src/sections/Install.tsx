import type { Strings } from '../i18n/strings'
import type { PageStrings } from '../i18n/pages'
import { DownloadButton } from '../components/DownloadButton'
import type { CSSProperties } from 'react'
import { MimiPose } from '../mimi/Mimi'
import { asset } from '../asset'
import { Poke } from '../poke/Poke'
import { Ichigo } from '../ichigo/Ichigo'

interface Props {
  t: Strings
  p: PageStrings
  version: string | null
  sha: string | null
}

export function Install({ t, p, version, sha }: Props) {
  const v = p.verify
  return (
    <section className="install" id="instalar" data-nav="section">
      <div className="wrap install__box" style={{ '--pattern': `url(${asset('img/loader/pattern.png')})` } as CSSProperties}>
        <MimiPose pose="lying" className="install__mimi" />
        <Poke whenVisible className="install__poke" size={120} />
        <Ichigo className="install__ichigo" size={120} />
        <h2>{t.install.title}</h2>
        <ol className="install__steps">
          {t.install.steps.map((s, i) => (
            <li key={i}>{s}</li>
          ))}
        </ol>
        <p className="install__after">{t.install.after}</p>
        <DownloadButton label={t.hero.download} version={version} />

        <div className="install__safe">
          <h3>{t.install.safeTitle}</h3>
          <ul>
            {t.install.safe.map((s) => <li key={s}>{s}</li>)}
          </ul>
          <a href="#duvidas">{t.install.moreQuestions}</a>
        </div>

        <details className="verify">
          <summary>{v.title}</summary>
          <p>{v.text}</p>
          {sha && version ? (
            <p className="verify__sha">
              <span>{v.label}{version}</span>
              <code>{sha}</code>
            </p>
          ) : (
            <p>{v.unknown}</p>
          )}
          <p>{v.computer}</p>
          <pre className="verify__cmd">
            <code>{'sha256sum Listonatha.apk            # Linux\nshasum -a 256 Listonatha.apk        # macOS\ncertutil -hashfile Listonatha.apk SHA256   # Windows'}</code>
          </pre>
          <p>{v.app}</p>
        </details>
      </div>
    </section>
  )
}
