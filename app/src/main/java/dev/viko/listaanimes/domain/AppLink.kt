package dev.viko.listaanimes.domain

/** Destino pedido de fora do app (link do AniList, notificação, atalho). */
sealed interface AppLink {
    data class Media(val id: Int) : AppLink
    data class Character(val id: Int) : AppLink
    data class Studio(val id: Int) : AppLink
    data class User(val name: String) : AppLink
}

/** Links anilist.co/{anime,manga,character,studio,user}/... viram destinos do app; o resto fica com o navegador. */
object AniListLink {
    fun parse(scheme: String?, host: String?, path: List<String>): AppLink? {
        if (scheme !in setOf("https", "http") || host?.removePrefix("www.") != "anilist.co") return null
        val section = path.getOrNull(0) ?: return null
        val arg = path.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        return when (section) {
            "anime", "manga" -> arg.toIntOrNull()?.let { AppLink.Media(it) }
            "character" -> arg.toIntOrNull()?.let { AppLink.Character(it) }
            "studio" -> arg.toIntOrNull()?.let { AppLink.Studio(it) }
            "user" -> AppLink.User(arg)
            else -> null
        }
    }
}
