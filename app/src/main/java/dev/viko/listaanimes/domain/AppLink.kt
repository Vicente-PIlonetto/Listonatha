package dev.viko.listaanimes.domain

/** Destino pedido de fora do app (link do AniList, notificação, atalho). */
sealed interface AppLink {
    data class Media(val id: Int) : AppLink
    data class Character(val id: Int) : AppLink
    data class Studio(val id: Int) : AppLink
    data class Staff(val id: Int) : AppLink
    data class User(val name: String) : AppLink
    data class Activity(val id: Int) : AppLink
    data class Thread(val id: Int) : AppLink
    data object Search : AppLink
    data object Schedule : AppLink
    data object MyList : AppLink
}

/** Atalhos do ícone do app (segurar o ícone no lançador). [id] vai no extra do intent. */
enum class AppShortcut(val id: String, val link: AppLink) {
    SEARCH("buscar", AppLink.Search),
    SCHEDULE("agenda", AppLink.Schedule),
    MY_LIST("lista", AppLink.MyList);

    companion object {
        const val EXTRA = "atalho"
        fun fromExtra(v: String?): AppLink? = entries.firstOrNull { it.id == v }?.link
    }
}

/** Links anilist.co/{anime,manga,character,staff,studio,user,activity,forum/thread}/... viram destinos do app; o resto fica com o navegador. */
object AniListLink {
    fun parse(scheme: String?, host: String?, path: List<String>): AppLink? {
        if (scheme !in setOf("https", "http") || host?.removePrefix("www.") != "anilist.co") return null
        val section = path.getOrNull(0) ?: return null
        val arg = path.getOrNull(1)?.takeIf { it.isNotBlank() } ?: return null
        return when (section) {
            "anime", "manga" -> arg.toIntOrNull()?.let { AppLink.Media(it) }
            "character" -> arg.toIntOrNull()?.let { AppLink.Character(it) }
            "studio" -> arg.toIntOrNull()?.let { AppLink.Studio(it) }
            "staff" -> arg.toIntOrNull()?.let { AppLink.Staff(it) }
            "user" -> AppLink.User(arg)
            "activity" -> arg.toIntOrNull()?.let { AppLink.Activity(it) }
            "forum" -> if (arg == "thread") path.getOrNull(2)?.toIntOrNull()?.let { AppLink.Thread(it) } else null
            else -> null
        }
    }
}
