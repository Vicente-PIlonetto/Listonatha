import { useEffect, useState } from 'react'
import { strings, type Strings } from './strings'

export type Lang = 'pt' | 'en'

/** The first of the browser's languages the site has; English otherwise. */
export function detectLang(browserLanguages: readonly string[]): Lang {
  for (const l of browserLanguages) {
    const code = l.toLowerCase()
    if (code.startsWith('pt')) return 'pt'
    if (code.startsWith('en')) return 'en'
  }
  return 'en'
}

function browserLanguages(): readonly string[] {
  if (navigator.languages?.length) return navigator.languages
  return navigator.language ? [navigator.language] : []
}

/** The site's language follows the browser, including changes while the page is open. */
export function useLang(): { lang: Lang; t: Strings } {
  const [lang, setLang] = useState<Lang>(() => detectLang(browserLanguages()))

  useEffect(() => {
    document.documentElement.lang = lang === 'pt' ? 'pt-BR' : 'en'
  }, [lang])

  useEffect(() => {
    const on = () => setLang(detectLang(browserLanguages()))
    window.addEventListener('languagechange', on)
    return () => window.removeEventListener('languagechange', on)
  }, [])

  return { lang, t: strings[lang] }
}
