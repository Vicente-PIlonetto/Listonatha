package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.settings.SettingsRepository
import dev.viko.listaanimes.domain.Achievement
import dev.viko.listaanimes.domain.AchievementId
import dev.viko.listaanimes.domain.AchievementInput
import dev.viko.listaanimes.domain.Achievements
import dev.viko.listaanimes.domain.Egg
import dev.viko.listaanimes.domain.Selo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Vigia as conquistas da conta: quando um nível sobe, avisa (aviso dentro do app, estilo Steam).
 * A primeira verificação só registra os níveis atuais, para não despejar tudo de uma vez.
 */
class AchievementWatcher(
    private val settings: SettingsRepository,
    private val social: SocialRepository,
    private val history: ActivityHistoryRepository,
    private val perks: suspend () -> Set<Selo>,
) {
    private val _unlocked = MutableSharedFlow<List<Achievement>>(extraBufferCapacity = 8)
    val unlocked: SharedFlow<List<Achievement>> = _unlocked
    private var remote: AchievementInput? = null
    /** De quem são os números de [remote]. */
    private var account: Int? = null
    private val lock = Mutex()

    /** Baixa os números públicos da conta (depois de sincronizar) e verifica. */
    suspend fun refresh() {
        val id = settings.viewerIdNow() ?: return
        val base = runCatching { social.achievementInput(id) }.getOrNull() ?: return
        remote = base.copy(followers = runCatching { social.followCounts(id).first }.getOrNull())
        account = id
        check()
    }

    /** Verifica com os números já baixados mais o que é local (segredos, sequência). */
    suspend fun check() = lock.withLock {
        val base = remote ?: return@withLock
        val s = settings.current()
        val days = runCatching { history.episodesPerDay() }.getOrNull()
        val now = Achievements.evaluate(base.copy(
            eggs = s.eggsFound.count { k -> Egg.entries.any { it.key == k } },
            streak = days?.let { Achievements.longestStreak(it) },
            selos = runCatching { perks() }.getOrDefault(emptySet()),
        ))
        val owner = account
        if (owner != null && now.any { it.id == AchievementId.PLATINUM && it.unlocked }) settings.addPlatinum(owner)
        val seen = settings.achievementsSeen()
        val levels = now.associate { it.id to it.level }
        if (seen == null) { settings.setAchievementsSeen(levels); return@withLock }
        val up = Achievements.newlyUnlocked(now, seen)
        settings.setAchievementsSeen(seen + levels.filter { (k, v) -> v > (seen[k] ?: 0) })
        if (up.isNotEmpty()) _unlocked.tryEmit(up)
    }
}
