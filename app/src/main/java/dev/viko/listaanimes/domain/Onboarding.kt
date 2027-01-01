package dev.viko.listaanimes.domain

/** Primeiros passos: só na primeira vez que o app é aberto, antes do login. */
object Onboarding {
    const val STEPS = 5

    /** Quem já entrou alguma vez neste aparelho não vê, mesmo vindo de uma versão sem os primeiros passos. */
    fun shouldShow(done: Boolean, loggedOut: Boolean, savedAccounts: Int): Boolean = !done && loggedOut && savedAccounts == 0

    fun step(saved: Int): Int = saved.coerceIn(0, STEPS - 1)
}

/** Obra de exemplo dos primeiros passos: nada daqui vai para o AniList. */
data class DemoEntry(val media: Media, val status: ListStatus, val progress: Int, val score: Int = 0)

/** Os gestos que a pessoa experimenta no fim. */
enum class DemoTask { PLUS, HOLD, SCORE }

object OnboardingDemo {
    private fun media(id: Int, romaji: String, english: String, native: String, episodes: Int, cover: String, color: String) = Media(
        id = id, kind = MediaKind.ANIME, titleRomaji = romaji, titleEnglish = english, titleNative = native, episodes = episodes,
        coverLarge = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/$cover",
        coverMedium = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/small/$cover", coverColor = color,
    )

    val entries: List<DemoEntry> = listOf(
        DemoEntry(media(154587, "Sousou no Frieren", "Frieren: Beyond Journey’s End", "葬送のフリーレン", 28, "bx154587-qQTzQnEJJ3oB.jpg", "#bbf1a1"), ListStatus.CURRENT, 12),
        DemoEntry(media(101922, "Kimetsu no Yaiba", "Demon Slayer", "鬼滅の刃", 26, "bx101922-WBsBl0ClmgYL.jpg", "#f1c9ae"), ListStatus.CURRENT, 25),
        DemoEntry(media(16498, "Shingeki no Kyojin", "Attack on Titan", "進撃の巨人", 25, "bx16498-buvcRTBx4NSm.jpg", "#f1a143"), ListStatus.PLANNING, 0),
    )

    /** O mesmo que a lista de verdade faz: começa, avança e completa no último episódio. */
    fun plusOne(e: DemoEntry): DemoEntry {
        val total = e.media.episodes
        if (total != null && e.progress >= total) return e
        val next = e.progress + 1
        return e.copy(progress = next, status = if (next == total) ListStatus.COMPLETED else ListStatus.CURRENT)
    }

    fun withStatus(e: DemoEntry, status: ListStatus): DemoEntry =
        e.copy(status = status, progress = if (status == ListStatus.COMPLETED) e.media.episodes ?: e.progress else e.progress)
}
