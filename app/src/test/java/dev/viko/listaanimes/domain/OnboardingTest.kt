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
}
