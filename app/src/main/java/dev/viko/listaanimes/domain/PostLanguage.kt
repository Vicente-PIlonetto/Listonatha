package dev.viko.listaanimes.domain

/** Decide quando oferecer a tradução de uma postagem: só com texto suficiente e em outro idioma. */
object PostLanguage {
    private const val MIN_LETTERS = 12
    private const val MIN_CJK = 4
    private val LINK = Regex("""\[([^\]]*)]\([^)]*\)""")
    private val NOISE = Regex("""(img|webm|youtube)\d*%?\([^)]*\)|https?://\S+|<[^>]+>|@\w+|~!|!~|~~~|[*_`#>]+""")

    /** O texto sem marcação, links, imagens e menções; null se for curto demais para reconhecer o idioma. */
    fun sample(text: String): String? {
        val plain = text.replace(Regex("""(img|webm|youtube)\d*%?\([^)]*\)"""), " ").replace(LINK, "$1").replace(NOISE, " ").replace(Regex("""\s+"""), " ").trim()
        val cjk = plain.count { it in '\u3040'..'\u30ff' || it in '\u4e00'..'\u9fff' || it in '\uac00'..'\ud7af' }
        return plain.takeIf { cjk >= MIN_CJK || plain.count(Char::isLetter) >= MIN_LETTERS }
    }

    /** Idioma de origem para traduzir, ou null quando já é o da pessoa ou não dá para traduzir. */
    fun source(detected: String, mine: String): String? {
        if (detected == "und" || detected.endsWith("-Latn")) return null
        return detected.substringBefore('-').takeIf { it != mine.substringBefore('-') }
    }
}
