package dev.viko.listaanimes.data.update

import dev.viko.listaanimes.domain.AppVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseParserTest {
    private val json = """
    [
      {"tag_name":"v1.6.0","draft":true,"prerelease":false,"body":"rascunho","assets":[{"name":"Listonatha.apk","browser_download_url":"https://g/d.apk","size":5}]},
      {"tag_name":"v1.5.1","draft":false,"prerelease":true,"body":"beta","assets":[]},
      {"tag_name":"v1.5.0","draft":false,"prerelease":false,"body":"Novidades\nSHA-256: ab","assets":[{"name":"notas.txt","browser_download_url":"https://g/n.txt","size":1},{"name":"Listonatha.apk","browser_download_url":"https://g/1.5.0.apk","size":123}]},
      {"tag_name":"v1.0","draft":false,"prerelease":false,"body":null,"assets":[]},
      {"tag_name":"teste","draft":false,"prerelease":false,"body":"","assets":[]}
    ]
    """.trimIndent()

    @Test fun skipsDraftsPrereleasesAndBadTags() {
        assertEquals(listOf(AppVersion(1, 5, 0), AppVersion(1, 0, 0)), ReleaseParser.parse(json).map { it.version })
    }

    @Test fun picksApkAsset() {
        val r = ReleaseParser.parse(json).first()
        assertEquals("https://g/1.5.0.apk", r.apkUrl)
        assertEquals(123L, r.apkSize)
        assertTrue(r.notes.startsWith("Novidades"))
    }

    @Test fun releaseWithoutApkStillCounts() {
        val r = ReleaseParser.parse(json).last()
        assertNull(r.apkUrl)
        assertEquals("", r.notes)
    }

    @Test fun garbageIsEmpty() {
        assertTrue(ReleaseParser.parse("{\"message\":\"API rate limit exceeded\"}").isEmpty())
        assertTrue(ReleaseParser.parse("not json").isEmpty())
    }

    @Test fun testersAlsoSeePrereleases() {
        val pre = """[{"tag_name":"v1.6.0-test1","draft":false,"prerelease":true,"body":"","assets":[{"name":"a.apk","browser_download_url":"https://g/t.apk","size":1}]}]"""
        assertTrue(ReleaseParser.parse(pre).isEmpty())
        val r = ReleaseParser.parse(pre, prereleases = true).single()
        assertEquals(AppVersion(1, 6, 0, pre = 1), r.version)
        assertTrue(r.prerelease)
    }
}
