package dev.viko.listaanimes.domain

/**
 * Easter egg do Shinji Hirako: a Sakanade aparece ao lado do campo Shikai e vira o perfil de cabeça para baixo.
 * O AniList guarda o campo dentro da descrição (`__Shikai:__ Sakanade`), então ele sai do texto e vira um cartão.
 */
object Sakanade {
    const val HIRAKO = 1084

    private val shikaiLine = Regex("""^[ \t]*__Shikai:__[ \t]*(.+?)[ \t]*$\n?""", RegexOption.MULTILINE)

    /** Valor do Shikai e a descrição sem essa linha; null quando o campo não está lá. */
    fun split(description: String): Pair<String, String>? {
        val m = shikaiLine.find(description) ?: return null
        val rest = description.removeRange(m.range).trimStart('\n')
        return m.groupValues[1] to rest
    }
}
