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
    /** Obras com nota (anime + mangá). */
    val scored: Int? = null,
    /** Obras com nota máxima (10/10, 100, 5 estrelas...). */
    val perfect: Int? = null,
    /** Easter eggs achados: só se sabe no próprio aparelho (null nos perfis dos outros). */
    val eggs: Int? = null,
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

enum class AchievementId { ANIME, EPISODES, TIME, CHAPTERS, MANGA, READING, SCORED, PERFECT, GENRES, MOVIES, EXTRAS, FAVOURITES, FOLLOWERS, STREAK, EGGS, EARLY, SUPPORTER, PLATINUM }

/** Segredos do app que contam para a conquista de easter eggs. Nova entrada aqui = conquista com mais um nível possível. */
enum class Egg(val key: String) {
    MIMI_SEEN("mimi_seen"),
    MIMI_SCARED("mimi_scared"),
    SECRET_PROFILE("secret_profile"),
    HIDDEN_PHOTO("hidden_photo"),
    DEV_TOOLS("dev_tools"),
    SAKANADE("sakanade"),
    SIX_SEVEN("six_seven"),
}

/** [level] de 0 (nada) a [thresholds].size; [next] é a meta do próximo nível (null = completo). */
data class Achievement(val id: AchievementId, val value: Int, val thresholds: List<Int>, val level: Int, val next: Int?) {
    val maxed: Boolean get() = level == thresholds.size
    val unlocked: Boolean get() = level > 0
}

object Achievements {
    const val GENRE_MIN = 5
    /** Minutos por capítulo para estimar o tempo de leitura (o AniList não guarda). */
    const val MINUTES_PER_CHAPTER = 5

    private val defs: List<Pair<AchievementId, Pair<List<Int>, (AchievementInput) -> Int?>>> = listOf(
        AchievementId.ANIME to (listOf(10, 50, 100, 250, 500) to { i -> i.completedAnime }),
        AchievementId.EPISODES to (listOf(100, 500, 1000, 5000, 10000) to { i -> i.episodes }),
        AchievementId.TIME to (listOf(24, 168, 720, 2400, 8760) to { i -> i.minutes?.div(60) }),
        AchievementId.CHAPTERS to (listOf(100, 1000, 5000, 10000) to { i -> i.chapters }),
        AchievementId.MANGA to (listOf(5, 25, 100) to { i -> i.completedManga }),
        AchievementId.READING to (listOf(10, 50, 200, 500) to { i -> i.chapters?.let { it * MINUTES_PER_CHAPTER / 60 } }),
        AchievementId.SCORED to (listOf(10, 50, 200, 500) to { i -> i.scored }),
        AchievementId.PERFECT to (listOf(1, 10, 25) to { i -> i.perfect }),
        AchievementId.GENRES to (listOf(5, 10, 15) to { i -> i.genres }),
        AchievementId.MOVIES to (listOf(5, 25, 100) to { i -> i.movies }),
        AchievementId.EXTRAS to (listOf(10, 50, 150) to { i -> i.extras }),
        AchievementId.FAVOURITES to (listOf(5, 25, 75) to { i -> i.favourites }),
        AchievementId.FOLLOWERS to (listOf(5, 25, 100) to { i -> i.followers }),
        AchievementId.STREAK to (listOf(3, 7, 30) to { i -> i.streak }),
        AchievementId.EGGS to ((1..Egg.entries.size).toList() to { i -> i.eggs }),
        AchievementId.EARLY to (listOf(1) to { i -> if (Selo.EARLY_ADOPTER in i.selos) 1 else 0 }),
        AchievementId.SUPPORTER to (listOf(1) to { i -> if (Selo.APOIADOR in i.selos) 1 else 0 }),
    )

    /** Selos dados à mão: não contam para a platina, ninguém consegue só usando o app. */
    private val GIVEN = setOf(AchievementId.EARLY, AchievementId.SUPPORTER)

    /** As conquistas com valor conhecido e, no fim, a platina. */
    fun evaluate(input: AchievementInput): List<Achievement> = levels(input).let { it + listOfNotNull(platinum(it)) }

    /** Todas no nível máximo. Se falta saber alguma (os segredos dos outros, por exemplo), não aparece. */
    private fun platinum(list: List<Achievement>): Achievement? {
        val counted = list.filter { it.id !in GIVEN }
        val total = defs.count { it.first !in GIVEN }
        if (counted.size < total) return null
        val done = counted.count { it.maxed }
        val level = if (done == total) 1 else 0
        return Achievement(AchievementId.PLATINUM, done, listOf(total), level, total.takeIf { level == 0 })
    }

    /** Só as conquistas com valor conhecido; as de selo só aparecem para quem tem o selo. */
    private fun levels(input: AchievementInput): List<Achievement> = defs.mapNotNull { (id, d) ->
        val (thresholds, of) = d
        val v = of(input) ?: return@mapNotNull null
        if (id in GIVEN && v == 0) return@mapNotNull null
        val level = thresholds.count { v >= it }
        Achievement(id, v, thresholds, level, thresholds.getOrNull(level))
    }

    /**
     * Sequência atual: dias seguidos com algo > 0 terminando hoje, ou ontem (o dia de hoje ainda não acabou,
     * como no Duolingo: a chama só apaga se passar um dia inteiro sem nada).
     */
    fun currentStreak(days: Map<LocalDate, Int>, today: LocalDate): Int {
        var d = if ((days[today] ?: 0) > 0) today else today.minusDays(1)
        var n = 0
        while ((days[d] ?: 0) > 0) { n++; d = d.minusDays(1) }
        return n
    }

    /** Níveis que subiram desde [seen] (id -> nível). Conquista nova na lista conta a partir do nível 1. */
    fun newlyUnlocked(now: List<Achievement>, seen: Map<AchievementId, Int>): List<Achievement> =
        now.filter { it.level > (seen[it.id] ?: 0) }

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
