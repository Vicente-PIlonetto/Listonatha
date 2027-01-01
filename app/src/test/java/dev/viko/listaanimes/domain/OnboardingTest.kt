package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingTest {
    @Test fun onlyOnTheFirstOpening() {
        assertEquals(true, Onboarding.shouldShow(done = false, loggedOut = true, savedAccounts = 0))
        assertEquals(false, Onboarding.shouldShow(done = true, loggedOut = true, savedAccounts = 0))
    }
    @Test fun whoAlreadyUsesTheAppNeverSeesIt() {
        assertEquals(false, Onboarding.shouldShow(done = false, loggedOut = false, savedAccounts = 0))
        assertEquals(false, Onboarding.shouldShow(done = false, loggedOut = true, savedAccounts = 1))
    }
    @Test fun savedStepIsAlwaysValid() {
        assertEquals(0, Onboarding.step(-3)); assertEquals(1, Onboarding.step(1)); assertEquals(Onboarding.STEPS - 1, Onboarding.step(99))
    }
    private val sample = DemoEntry(Media(id = 1, kind = MediaKind.ANIME, titleRomaji = "A", episodes = 3), ListStatus.PLANNING, 0)

    @Test fun thereAreFiveSteps() = assertEquals(5, Onboarding.STEPS)

    @Test fun theDemoAdvancesLikeTheRealList() {
        val one = OnboardingDemo.plusOne(sample)
        assertEquals(1, one.progress); assertEquals(ListStatus.CURRENT, one.status)
        val end = OnboardingDemo.plusOne(OnboardingDemo.plusOne(one))
        assertEquals(3, end.progress); assertEquals(ListStatus.COMPLETED, end.status)
        assertEquals("não passa do último episódio", end, OnboardingDemo.plusOne(end))
    }

    @Test fun completingTheDemoFillsTheProgress() {
        assertEquals(3, OnboardingDemo.withStatus(sample, ListStatus.COMPLETED).progress)
        assertEquals(0, OnboardingDemo.withStatus(sample, ListStatus.PAUSED).progress)
    }

    @Test fun samplesHaveATitleInEveryLanguage() {
        val e = OnboardingDemo.entries
        assertEquals(3, e.size)
        e.forEach { d -> assertEquals(3, setOf(d.media.titleRomaji, d.media.titleEnglish, d.media.titleNative).filterNotNull().size) }
    }
}
