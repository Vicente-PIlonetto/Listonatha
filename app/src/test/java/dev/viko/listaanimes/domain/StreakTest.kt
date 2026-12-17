package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakTest {
    private val today = LocalDate.of(2026, 12, 17)

    @Test fun countsBackFromToday() {
        val days = mapOf(today to 2, today.minusDays(1) to 1, today.minusDays(2) to 4, today.minusDays(4) to 1)
        assertEquals(3, Achievements.currentStreak(days, today))
    }

    @Test fun nothingYetTodayKeepsYesterdaysStreak() {
        val days = mapOf(today.minusDays(1) to 1, today.minusDays(2) to 1)
        assertEquals(2, Achievements.currentStreak(days, today))
    }

    @Test fun aFullDayWithoutBreaksIt() {
        assertEquals(0, Achievements.currentStreak(mapOf(today.minusDays(2) to 3), today))
    }

    @Test fun flameChangesColorWithDays() {
        assertEquals(FlameTier.OFF, FlameTier.of(0))
        assertEquals(FlameTier.HOT, FlameTier.of(12))
        assertEquals(FlameTier.LEGEND, FlameTier.of(365))
    }

    @Test fun onlyRaisedLevelsPopUp() {
        val now = Achievements.evaluate(AchievementInput(completedAnime = 60, episodes = 50))
        val up = Achievements.newlyUnlocked(now, mapOf(AchievementId.ANIME to 1, AchievementId.EPISODES to 0))
        assertEquals(listOf(AchievementId.ANIME), up.map { it.id })
    }
}
