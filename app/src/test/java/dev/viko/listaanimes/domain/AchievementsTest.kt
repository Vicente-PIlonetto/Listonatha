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

    @Test fun timeCountsWholeHours() {
        assertEquals(168, of(AchievementInput(minutes = 168 * 60 + 30), AchievementId.TIME)!!.value)
    }

    @Test fun readingTimeIsEstimatedFromChapters() {
        assertEquals(50, of(AchievementInput(chapters = 600), AchievementId.READING)!!.value)
    }

    @Test fun eggsHaveOneLevelPerSecretAndOnlyShowWhenKnown() {
        assertNull(of(AchievementInput(), AchievementId.EGGS))
        val a = of(AchievementInput(eggs = 2), AchievementId.EGGS)!!
        assertEquals(Egg.entries.size, a.thresholds.size)
        assertEquals(2, a.level)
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

    private val everything = AchievementInput(
        completedAnime = 99999, episodes = 99999, minutes = 9999999, chapters = 99999, scored = 99999, perfect = 999, eggs = Egg.entries.size,
        completedManga = 999, genres = 99, movies = 999, extras = 999, favourites = 999, followers = 999, streak = 99,
    )

    @Test fun platinumComesWithEveryAchievementAtTheTop() {
        // Selos (early adopter, apoiador) não entram: ninguém consegue esses só usando o app.
        val a = of(everything, AchievementId.PLATINUM)!!
        assertTrue(a.maxed); assertEquals(15, a.value)
    }

    @Test fun oneMissingLevelHoldsThePlatinum() {
        val a = of(everything.copy(movies = 99), AchievementId.PLATINUM)!!
        assertFalse(a.unlocked); assertEquals(14, a.value); assertEquals(15, a.next)
    }

    @Test fun platinumIsLeftOutWhenSomethingIsUnknown() {
        assertNull(of(everything.copy(eggs = null), AchievementId.PLATINUM))
    }
}
