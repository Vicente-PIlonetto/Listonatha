package dev.viko.listaanimes.domain

import java.time.LocalDate

/**
 * Números públicos de um perfil (estatísticas do AniList + selos + mapa de calor), iguais para qualquer pessoa:
 * assim as conquistas de alguém aparecem do mesmo jeito no app de todo mundo. null = não se sabe (não conta).
 */
data class AchievementInput(
    val completedAnime: Int? = null,
    val episodes: Int? = null,
    val minutes: Int? = null,
    val chapters: Int? = null,
    val completedManga: Int? = null,
    /** Gêneros com pelo menos [Achievements.GENRE_MIN] obras na lista. */
    val genres: Int? = null,
    val movies: Int? = null,
    /** OVA, ONA e especiais. */
    val extras: Int? = null,
    val favourites: Int? = null,
    val followers: Int? = null,
    /** Maior sequência de dias seguidos com atividade (ou episódio, no próprio perfil). */
    val streak: Int? = null,
    val selos: Set<Selo> = emptySet(),
)

enum class AchievementId { ANIME, EPISODES, TIME, CHAPTERS, MANGA, GENRES, MOVIES, EXTRAS, FAVOURITES, FOLLOWERS, STREAK, EARLY, SUPPORTER }

/** [level] de 0 (nada) a [thresholds].size; [next] é a meta do próximo nível (null = completo). */
data class Achievement(val id: AchievementId, val value: Int, val thresholds: List<Int>, val level: Int, val next: Int?) {
    val maxed: Boolean get() = level == thresholds.size
    val unlocked: Boolean get() = level > 0
}

object Achievements {
    const val GENRE_MIN = 5

    private val defs: List<Pair<AchievementId, Pair<List<Int>, (AchievementInput) -> Int?>>> = listOf(
        AchievementId.ANIME to (listOf(10, 50, 100, 250, 500) to { i -> i.completedAnime }),
        AchievementId.EPISODES to (listOf(100, 500, 1000, 5000, 10000) to { i -> i.episodes }),
        AchievementId.TIME to (listOf(1, 7, 30, 100, 365) to { i -> i.minutes?.div(1440) }),
        AchievementId.CHAPTERS to (listOf(100, 1000, 5000, 10000) to { i -> i.chapters }),
        AchievementId.MANGA to (listOf(5, 25, 100) to { i -> i.completedManga }),
        AchievementId.GENRES to (listOf(5, 10, 15) to { i -> i.genres }),
        AchievementId.MOVIES to (listOf(5, 25, 100) to { i -> i.movies }),
        AchievementId.EXTRAS to (listOf(10, 50, 150) to { i -> i.extras }),
        AchievementId.FAVOURITES to (listOf(5, 25, 75) to { i -> i.favourites }),
        AchievementId.FOLLOWERS to (listOf(5, 25, 100) to { i -> i.followers }),
        AchievementId.STREAK to (listOf(3, 7, 30) to { i -> i.streak }),
        AchievementId.EARLY to (listOf(1) to { i -> if (Selo.EARLY_ADOPTER in i.selos) 1 else 0 }),
        AchievementId.SUPPORTER to (listOf(1) to { i -> if (Selo.APOIADOR in i.selos) 1 else 0 }),
    )

    /** Só as conquistas com valor conhecido; as de selo só aparecem para quem tem o selo. */
    fun evaluate(input: AchievementInput): List<Achievement> = defs.mapNotNull { (id, d) ->
        val (thresholds, of) = d
        val v = of(input) ?: return@mapNotNull null
        if ((id == AchievementId.EARLY || id == AchievementId.SUPPORTER) && v == 0) return@mapNotNull null
        val level = thresholds.count { v >= it }
        Achievement(id, v, thresholds, level, thresholds.getOrNull(level))
    }

    /** Maior sequência de dias seguidos com algo > 0. */
    fun longestStreak(days: Map<LocalDate, Int>): Int {
        val on = days.filterValues { it > 0 }.keys.sorted()
        var best = 0; var cur = 0; var prev: LocalDate? = null
        for (d in on) {
            cur = if (prev != null && prev.plusDays(1) == d) cur + 1 else 1
            best = maxOf(best, cur); prev = d
        }
        return best
    }
}
