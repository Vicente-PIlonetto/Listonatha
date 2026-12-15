package dev.viko.listaanimes.domain

/**
 * Notas de uma release do GitHub. Podem vir separadas por idioma com `<!-- lang:xx -->`;
 * sem marcação, o texto é português (como as releases antigas). A linha `SHA-256:` não é mostrada.
 */
object ReleaseNotes {
    data class Notes(val lang: String, val text: String)

    private val MARK = Regex("""<!--\s*lang:([A-Za-z-]+)\s*-->""")
    private val HASH = Regex("""(?im)^\s*SHA-256:.*$""")

    fun pick(body: String, appLang: String): Notes {
        val clean = HASH.replace(body, "")
        val marks = MARK.findAll(clean).toList()
        if (marks.isEmpty()) return Notes("pt-BR", clean.trim())
        val sections = marks.mapIndexed { i, m ->
            val end = marks.getOrNull(i + 1)?.range?.first ?: clean.length
            Notes(m.groupValues[1], clean.substring(m.range.last + 1, end).trim())
        }
        fun base(tag: String) = tag.substringBefore('-').lowercase()
        return sections.firstOrNull { it.lang.equals(appLang, true) }
            ?: sections.firstOrNull { base(it.lang) == base(appLang) }
            ?: sections.firstOrNull { base(it.lang) == "en" }
            ?: sections.first()
    }
}
