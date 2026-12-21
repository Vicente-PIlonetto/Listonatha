import type { Route } from '../router/router'
import type { Strings } from './strings'
import type { PageStrings } from './pages'

/** Title and description of each page, for the browser tab, search engines and link previews. */
export function pageHead(route: Route, t: Strings, p: PageStrings): { title: string; description: string } {
  const page = {
    home: [t.meta.title, t.meta.description],
    about: [p.about.title, p.meta.about],
    cookies: [p.cookies.title, p.meta.cookies],
    terms: [p.terms.title, p.meta.terms],
    changes: [p.changes.title, p.meta.changes],
    supporters: [p.supporters.title, p.meta.supporters],
    notFound: [p.notFound.title, p.meta.notFound],
  }[route]
  return { title: route === 'home' ? page[0] : `${page[0]} · Listonatha`, description: page[1] }
}
