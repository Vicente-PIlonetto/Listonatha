package dev.viko.listaanimes.domain

/** Texto depois de uma edição, com a seleção nova. */
data class Edit(val text: String, val start: Int, val end: Int = start)

/** O que falta para o AniList aceitar um tópico. */
enum class ThreadIssue { TITLE, BODY, CATEGORY }

/** Regras de quem escreve postagens e tópicos (Markdown do AniList). */
object ComposeRules {
    val TITLE = 6..120
    val BODY = 10..30_000
    private val link = Regex("""https?://[^\s()<>"']+\.[^\s()<>"']+""")
    private val host = Regex("""https://files\.catbox\.moe/[A-Za-z0-9]+\.[A-Za-z0-9]+""")

    fun wrap(text: String, a: Int, b: Int, before: String, after: String): Edit {
        val from = minOf(a, b).coerceIn(0, text.length)
        val to = maxOf(a, b).coerceIn(0, text.length)
        return Edit(text.take(from) + before + text.substring(from, to) + after + text.drop(to), from + before.length, to + before.length)
    }

    /** Imagem numa linha só dela, com o cursor na linha seguinte. */
    fun image(text: String, at: Int, url: String): Edit {
        val i = at.coerceIn(0, text.length)
        val head = text.take(i)
        val piece = (if (head.isEmpty() || head.endsWith("\n")) "" else "\n") + "img($url)\n"
        return Edit(head + piece + text.drop(i), i + piece.length)
    }

    fun threadIssue(title: String, body: String, categories: Set<Int>): ThreadIssue? = when {
        title.trim().length !in TITLE -> ThreadIssue.TITLE
        body.trim().length !in BODY -> ThreadIssue.BODY
        categories.isEmpty() -> ThreadIssue.CATEGORY
        else -> null
    }

    /** Link de imagem colado; null se não for um endereço da web que caiba em img(). */
    fun imageLink(raw: String): String? = raw.trim().takeIf { link.matches(it) }

    /** Resposta do serviço de imagens: só vale se for um endereço dele. */
    fun hostLink(raw: String?): String? = raw?.trim()?.takeIf { host.matches(it) }
}
