package dev.viko.listaanimes.domain

import java.net.URI

/** Ícone que o próprio site declara (favicon), para o conector sem imagem escolhida. */
object SiteIcon {
    private val link = Regex("""<link\b[^>]*>""", RegexOption.IGNORE_CASE)
    private val attr = Regex("""([a-z-]+)\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""", RegexOption.IGNORE_CASE)

    /** Endereços para tentar, do maior ao menor, e por fim o /favicon.ico. SVG fica de fora: o Android não abre. */
    fun candidates(html: String, page: String): List<String> {
        val found = link.findAll(html).mapNotNull { m ->
            val a = attr.findAll(m.value).associate { g -> g.groupValues[1].lowercase() to g.groupValues.drop(2).firstOrNull { it.isNotEmpty() }.orEmpty() }
            val rel = a["rel"].orEmpty().lowercase().split(' ')
            val apple = rel.any { it.startsWith("apple-touch-icon") }
            if (!apple && "icon" !in rel) return@mapNotNull null
            val href = a["href"].orEmpty().replace("&amp;", "&").trim()
            if (href.isEmpty() || href.startsWith("data:", true) || href.substringBefore('?').endsWith(".svg", true) || "svg" in a["type"].orEmpty()) return@mapNotNull null
            val size = a["sizes"].orEmpty().lowercase().split(' ').mapNotNull { it.substringBefore('x').toIntOrNull() }.maxOrNull() ?: if (apple) 180 else 16
            resolve(page, href)?.let { it to size }
        }.sortedByDescending { it.second }.map { it.first }.toList()
        return (found + listOfNotNull(resolve(page, "/favicon.ico"))).distinct()
    }

    private fun resolve(page: String, href: String): String? =
        runCatching { URI(page).resolve(href.replace(" ", "%20")).toString() }.getOrNull()?.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
}
