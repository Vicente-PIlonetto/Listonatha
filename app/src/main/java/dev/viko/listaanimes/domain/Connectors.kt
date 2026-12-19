package dev.viko.listaanimes.domain

import kotlinx.serialization.Serializable

/**
 * Conector personalizado: um site ou app que a pessoa cadastra para buscar a obra ("Abrir em <nome>").
 * O app não traz nenhum pronto nem sugere sites; só existe o que o usuário adicionar.
 * [template] é a URL de busca com o marcador {título} (também aceita {titulo} e {title}).
 */
@Serializable
data class Connector(val name: String, val template: String, val anime: Boolean = true, val manga: Boolean = true) {
    fun appliesTo(kind: MediaKind) = if (kind == MediaKind.ANIME) anime else manga
    fun url(title: String): String = Connectors.fill(template, title)
}

object Connectors {
    const val MAX_NAME = 30
    private val markers = listOf("{título}", "{titulo}", "{title}", "{TÍTULO}", "{TITULO}", "{TITLE}")

    enum class Problem { EMPTY_NAME, NOT_HTTP, NO_MARKER, DUPLICATE, NO_KIND }

    /** Problema no cadastro (null = ok). [except] = nome do conector sendo editado. */
    fun check(c: Connector, existing: List<Connector>, except: String? = null): Problem? {
        val t = c.template.trim()
        return when {
            c.name.isBlank() -> Problem.EMPTY_NAME
            !(t.startsWith("https://", true) || t.startsWith("http://", true)) || t.length < 12 || ' ' in t -> Problem.NOT_HTTP
            markers.none { it in t } -> Problem.NO_MARKER
            !c.anime && !c.manga -> Problem.NO_KIND
            existing.any { it.name.equals(c.name.trim(), true) && !it.name.equals(except, true) } -> Problem.DUPLICATE
            else -> null
        }
    }

    /** Troca o marcador pelo título codificado para URL (espaço vira %20, que todo site aceita). */
    fun fill(template: String, title: String): String {
        val q = java.net.URLEncoder.encode(title.trim(), "UTF-8").replace("+", "%20")
        return markers.fold(template.trim()) { acc, m -> acc.replace(m, q) }
    }

    /** Domínio para mostrar na linha ("animes.example"). */
    fun host(template: String): String =
        template.substringAfter("://").substringBefore('/').substringBefore('?').removePrefix("www.")
}
