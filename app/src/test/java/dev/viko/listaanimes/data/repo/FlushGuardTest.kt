package dev.viko.listaanimes.data.repo

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A fila de uma conta nunca é enviada com o token de outra. */
class FlushGuardTest {
    private var token: String? = "t1"
    private var owner: Int? = 100
    private var active: Int? = 100
    private var ownerCalls = 0
    private val guard = FlushGuard(token = { token }, ownerOfToken = { ownerCalls++; owner }, activeAccount = { active })

    @Test fun sameAccountMayFlush() = runTest { assertTrue(guard.mayFlush()) }

    @Test fun otherAccountTokenBlocks() = runTest {
        owner = 200
        assertFalse(guard.mayFlush())
    }

    @Test fun ownerCheckedOncePerToken() = runTest {
        guard.mayFlush(); guard.mayFlush()
        assertEquals(1, ownerCalls)
    }

    @Test fun newTokenIsCheckedAgain() = runTest {
        assertTrue(guard.mayFlush())
        token = "t2"; owner = 200
        assertFalse(guard.mayFlush())
    }

    @Test fun noTokenBlocks() = runTest {
        token = null
        assertFalse(guard.mayFlush())
    }

    @Test fun ownerUnknownBlocks() = runTest {
        owner = null
        assertFalse(guard.mayFlush())
    }

    @Test fun verifiedBySyncSkipsQuery() = runTest {
        guard.markVerified("t1")
        assertTrue(guard.mayFlush())
        assertEquals(0, ownerCalls)
    }
}
