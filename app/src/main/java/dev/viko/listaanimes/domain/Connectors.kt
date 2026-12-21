package dev.viko.listaanimes.domain

import kotlinx.serialization.Serializable

/**
 * Conector personalizado: um site ou app que a pessoa cadastra para buscar a obra ("Abrir em <nome>").
 * O app não traz nenhum pronto nem sugere sites; só existe o que o usuário adicionar.
 * [template] é a URL de busca com o marcador {título} (também aceita {titulo} e {title}).
 */
@Serializable
data class Connector(val name: String, val template: String, val anime: Boolean = true, val manga: Boolean = true, val hentai: Boolean = false) {
    fun appliesTo(kind: MediaKind) = if (kind == MediaKind.ANIME) anime else manga

    /**
     * Obras do gênero Hentai só usam conectores marcados como Hentai (e só com a aba Hentai ligada);
     * os conectores de anime/mangá não aparecem nelas.
     */
    fun appliesTo(media: Media, hentaiOn: Boolean): Boolean =
        if (Connectors.isHentai(media)) hentaiOn && hentai else appliesTo(media.kind)
    fun url(title: String): String = Connectors.fill(template, title)
}

object Connectors {
    const val MAX_NAME = 30

    fun isHentai(m: Media) = m.genres.any { it.equals("Hentai", true) }
    private val markers = listOf("{título}", "{titulo}", "{title}", "{TÍTULO}", "{TITULO}", "{TITLE}")

    enum class Problem { EMPTY_NAME, NOT_HTTP, NO_MARKER, DUPLICATE, NO_KIND }

    /** Problema no cadastro (null = ok). [except] = nome do conector sendo editado. */
    fun check(c: Connector, existing: List<Connector>, except: String? = null): Problem? {
        val t = c.template.trim()
        return when {
            c.name.isBlank() -> Problem.EMPTY_NAME
            !(t.startsWith("https://", true) || t.startsWith("http://", true)) || t.length < 12 || ' ' in t -> Problem.NOT_HTTP
            markers.none { it in t } -> Problem.NO_MARKER
            !c.anime && !c.manga && !c.hentai -> Problem.NO_KIND
            existing.any { it.name.equals(c.name.trim(), true) && !it.name.equals(except, true) } -> Problem.DUPLICATE
            else -> null
        }
    }

    /**
     * Troca o marcador pelo título. Numa busca vai codificado para URL (espaço vira %20, que todo site aceita);
     * no caminho de uma página da obra ("/anime/{título}") vai como o site monta o endereço: "seitokai-ni-mo-ana-wa-aru".
     */
    fun fill(template: String, title: String): String {
        val q = if (usesSlug(template)) slug(title) else java.net.URLEncoder.encode(title.trim(), "UTF-8").replace("+", "%20")
        return markers.fold(template.trim()) { acc, m -> acc.replace(m, q) }
    }

    private val searchWords = setOf("s", "q", "search", "busca", "buscar", "pesquisa", "pesquisar", "procurar", "query", "keyword", "find")

    /** O marcador está no caminho de uma página (não numa busca)? Ex.: https://site/anime/{título}/. */
    fun usesSlug(template: String): Boolean {
        val t = template.trim()
        val at = markers.map { t.indexOf(it) }.filter { it >= 0 }.minOrNull() ?: return false
        val q = t.indexOf('?')
        if (q in 0 until at) return false
        val before = t.substring(0, at).trimEnd('/').substringAfterLast('/').lowercase()
        return before.isNotEmpty() && before !in searchWords
    }

    /** Buscas que quase todo site tem, para quando o endereço cadastrado não acha a obra (WordPress usa ?s=). */
    fun fallbacks(template: String): List<String> {
        val t = template.trim()
        val root = t.substringBefore("://") + "://" + t.substringAfter("://").substringBefore('/').substringBefore('?')
        return listOf("$root/?s={título}", "$root/search/{título}").filter { it != t }
    }

    /**
     * Nomes para tentar no site, do mais exato ao mais solto. Sites de anime costumam ter uma página só por
     * franquia e um nome diferente do AniList ("Shingeki no Kyojin" em vez de "Shingeki no Kyojin: The Final Season"),
     * e a busca deles exige todas as palavras: então tenta também sem pontuação, sem temporada/subtítulo,
     * o inglês, os sinônimos em letras latinas e as três primeiras palavras.
     */
    fun candidates(romaji: String?, english: String?, synonyms: List<String> = emptyList(), max: Int = 8): List<String> {
        val out = LinkedHashSet<String>()
        fun add(v: String?) { v?.trim()?.takeIf { it.length >= 2 }?.let { out += it } }
        for (title in listOf(romaji, english)) {
            if (title == null) continue
            add(title); add(clean(title)); add(clean(base(title)))
        }
        synonyms.filter { latin(it) }.forEach { add(clean(it)) }
        romaji?.let { r -> clean(base(r)).split(' ').filter { it.isNotBlank() }.takeIf { it.size > 3 }?.let { add(it.take(3).joinToString(" ")) } }
        return out.distinctBy { it.lowercase() }.take(max)
    }

    /** Só letras, números, espaço e hífen ("Aru!" vira "Aru"; "Kaguya-sama: Love" vira "Kaguya-sama Love"). */
    fun clean(t: String): String =
        t.replace(Regex("""[^\p{L}\p{N}\s-]"""), " ").replace(Regex("""\s+"""), " ").trim()

    private val seasonTail = Regex(
        """(\s+(the\s+)?final\s+season|\s+season\s*\d+|\s+\d+(st|nd|rd|th)\s+season|\s+(part|cour)\s*\d+|\s+(ii|iii|iv|v|vi)|\s+\d{1,2}|\s*\(.*\))+\s*$""",
        RegexOption.IGNORE_CASE,
    )

    /** O nome da franquia: corta o subtítulo (depois de ":" ou " - ") e a temporada no fim. */
    fun base(t: String): String {
        var b = t.substringBefore(':').substringBefore(" - ").substringBefore(" – ").trim()
        b = b.replace(seasonTail, "").trim()
        return b.ifBlank { t.trim() }
    }

    private fun latin(t: String) = t.isNotBlank() && t.count { it.code < 0x250 } >= t.length * 0.8

    /** Links do mesmo site numa página de busca (sem âncora nem parâmetros), com o texto de cada um. */
    fun links(html: String, host: String): Map<String, String> {
        val h = host.removePrefix("www.").lowercase()
        val out = LinkedHashMap<String, String>()
        Regex("""<a\b[^>]*href\s*=\s*["']([^"'#?]+)[^"']*["'][^>]*>(.*?)</a>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .findAll(html).forEach { m ->
                val url = m.groupValues[1].trim()
                val linkHost = if (url.startsWith("/")) h else url.substringAfter("://", "").substringBefore('/').removePrefix("www.").lowercase()
                if (linkHost == h) out.putIfAbsent(url.trimEnd('/'), m.groupValues[2].replace(Regex("<[^>]+>"), " ").trim())
            }
        return out
    }

    /**
     * A busca por [query] achou algo? Compara com a página de uma busca sem resultado ([baseline]): sobra algum link
     * novo cujo endereço ou texto tem a primeira palavra do nome. Assim serve para qualquer site, sem saber o HTML dele.
     */
    fun hasResults(html: String, baseline: Map<String, String>, host: String, query: String): Boolean {
        val word = slug(clean(query)).split('-').firstOrNull { it.length >= 3 } ?: return false
        val searchPath = Regex("""[/?&=](s|q|search|busca|query|keyword)[/=]""", RegexOption.IGNORE_CASE)
        return links(html, host).any { (url, text) ->
            url !in baseline && !searchPath.containsMatchIn(url) && (word in slug(url) || word in slug(text))
        }
    }

    /** Nome como endereço: minúsculas, sem acento, palavras ligadas por hífen ("Aru!" vira "aru"). */
    fun slug(t: String) = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD)
        .replace(Regex("""\p{M}"""), "").replace(Regex("""[^a-z0-9]+"""), "-").trim('-')

    /** Domínio para mostrar na linha ("animes.example"). */
    fun host(template: String): String =
        template.substringAfter("://").substringBefore('/').substringBefore('?').removePrefix("www.")
}
