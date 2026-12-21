import type { Lang } from '../i18n/lang'

export function formatDate(iso: string | null, lang: Lang): string {
  if (!iso) return ''
  return new Intl.DateTimeFormat(lang === 'pt' ? 'pt-BR' : 'en', { day: 'numeric', month: 'long', year: 'numeric' }).format(new Date(iso))
}
