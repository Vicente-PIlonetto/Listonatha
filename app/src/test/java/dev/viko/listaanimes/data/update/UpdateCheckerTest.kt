package dev.viko.listaanimes.data.update

import dev.viko.listaanimes.domain.AppVersion
import dev.viko.listaanimes.domain.UpdateDecision
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Busca no GitHub no máximo a cada 6 h; sem internet usa o que já sabia, e nunca bloqueia sem motivo. */
class UpdateCheckerTest {
    private class MemoryCache : UpdateCache {
        var json: String? = null
        var checkedAt = 0L
        override suspend fun read() = json?.let { it to checkedAt }
        override suspend fun write(json: String, at: Long) { this.json = json; checkedAt = at }
    }

    private fun release(tag: String) = """{"tag_name":"$tag","draft":false,"prerelease":false,"body":"","assets":[{"name":"a.apk","browser_download_url":"https://g/$tag.apk","size":1}]}"""
    private fun list(vararg tags: String) = tags.joinToString(",", "[", "]") { release(it) }

    private var clock = 100_000L
    private var fetches = 0
    private var online = true
    private var remote = list("v1.5.0", "v1.4.4")
    private val cache = MemoryCache()
    private var tester = false
    private fun checker(installed: String = "1.4.4") = UpdateChecker(
        cache, fetch = { fetches++; if (!online) throw java.io.IOException("offline"); remote },
        installed = AppVersion.parse(installed)!!, now = { clock }, tester = { tester },
    )

    @Test fun findsOptionalUpdate() = runTest {
        assertTrue(checker().check() is UpdateDecision.Optional)
    }

    @Test fun throttlesToSixHours() = runTest {
        val c = checker()
        c.check(); clock += 5 * 3600; c.check()
        assertEquals(1, fetches)
        clock += 2 * 3600; c.check()
        assertEquals(2, fetches)
    }

    @Test fun forceIgnoresThrottle() = runTest {
        val c = checker()
        c.check(); c.check(force = true)
        assertEquals(2, fetches)
    }

    @Test fun networkFailureUsesCache() = runTest {
        cache.write(list("v1.5.0", "v1.4.4"), at = 0)
        online = false
        assertTrue(checker().check() is UpdateDecision.Optional)
    }

    @Test fun networkFailureWithoutCacheIsUpToDate() = runTest {
        online = false
        assertEquals(UpdateDecision.UpToDate, checker().check())
    }

    @Test fun cachedBlockReevaluatedAgainstInstalledVersion() = runTest {
        remote = list("v1.9.0", "v1.8.0", "v1.7.0", "v1.6.0", "v1.5.0")
        cache.write(remote, at = clock)
        assertTrue(checker(installed = "1.5.0").check() is UpdateDecision.Required)
        online = false
        assertEquals(UpdateDecision.UpToDate, checker(installed = "1.9.0").check())
    }

    @Test fun badResponseKeepsPreviousCache() = runTest {
        cache.write(list("v1.5.0", "v1.4.4"), at = 0)
        remote = "{\"message\":\"API rate limit exceeded\"}"
        assertTrue(checker().check() is UpdateDecision.Optional)
    }

    @Test fun decisionIsPublished() = runTest {
        val c = checker()
        c.check()
        assertTrue(c.decision.value is UpdateDecision.Optional)
    }

    /** Muito atrás, mas sem internet agora: não bloqueia com a lista guardada (não teria como baixar). */
    @Test fun offlineNeverBlocksFromCache() = runTest {
        cache.write(list("v1.5.0", "v1.4.4", "v1.4.0", "v1.3.0"), at = clock) // guardada agora há pouco
        online = false
        val d = checker(installed = "1.2.0").check()
        assertTrue(d is UpdateDecision.Optional)
    }

    @Test fun onlineStillBlocks() = runTest {
        remote = list("v1.5.0", "v1.4.4", "v1.4.0", "v1.3.0")
        assertTrue(checker(installed = "1.2.0").check() is UpdateDecision.Required)
    }

    /** "Procurar atualização" sem internet e sem nada guardado: avisa que falhou, não que está atualizado. */
    @Test fun reportsFailedCheck() = runTest {
        online = false
        val c = checker()
        c.check(force = true)
        assertTrue(c.lastCheckFailed)
        online = true
        c.check(force = true)
        assertEquals(false, c.lastCheckFailed)
    }

    @Test fun onlyTestersAreOfferedTestBuilds() = runTest {
        remote = "[" + release("v1.5.0") + "," + release("v1.6.0-test1").replace("\"prerelease\":false", "\"prerelease\":true") + "]"
        assertEquals(UpdateDecision.UpToDate, checker("1.5.0").check())
        tester = true
        val d = checker("1.5.0").check()
        assertTrue(d is UpdateDecision.Optional && d.latest.version == AppVersion.parse("1.6.0-test1"))
    }
}
