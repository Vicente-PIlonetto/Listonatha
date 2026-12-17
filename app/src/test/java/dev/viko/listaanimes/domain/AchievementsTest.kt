package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AchievementsTest {
    private fun of(i: AchievementInput, id: AchievementId) = Achievements.evaluate(i).firstOrNull { it.id == id }

    @Test fun levelsAndNextGoal() {
        val a = of(AchievementInput(completedAnime = 120), AchievementId.ANIME)!!
        assertEquals(3, a.level)
        assertEquals(250, a.next)
        assertTrue(a.unlocked); assertFalse(a.maxed)
    }

    @Test fun belowFirstLevelIsLocked() {
        val a = of(AchievementInput(completedAnime = 3), AchievementId.ANIME)!!
        assertEquals(0, a.level); assertEquals(10, a.next); assertFalse(a.unlocked)
    }

    @Test fun maxedHasNoNext() {
        val a = of(AchievementInput(movies = 500), AchievementId.MOVIES)!!
        assertTrue(a.maxed); assertNull(a.next)
    }

    @Test fun unknownValuesAreLeftOut() {
        assertNull(of(AchievementInput(), AchievementId.EPISODES))
    }

    @Test fun timeCountsWholeDays() {
        assertEquals(7, of(AchievementInput(minutes = 7 * 1440 + 30), AchievementId.TIME)!!.value)
    }

    @Test fun badgeAchievementsOnlyForHolders() {
        assertNull(of(AchievementInput(), AchievementId.EARLY))
        assertTrue(of(AchievementInput(selos = setOf(Selo.EARLY_ADOPTER)), AchievementId.EARLY)!!.maxed)
    }

    @Test fun longestStreak() {
        val d = LocalDate.of(2026, 12, 1)
        val days = mapOf(d to 2, d.plusDays(1) to 1, d.plusDays(2) to 3, d.plusDays(4) to 1, d.plusDays(5) to 0, d.plusDays(6) to 1)
        assertEquals(3, Achievements.longestStreak(days))
        assertEquals(0, Achievements.longestStreak(emptyMap()))
    }
}
