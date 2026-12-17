package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Até 3 versões atrás: aviso que dá para adiar. Mais que isso: atualização obrigatória. */
class UpdatePolicyTest {
    private fun v(s: String) = AppVersion.parse(s)!!
    private fun rel(vararg tags: String) = tags.map { ReleaseInfo(v(it), notes = "", apkUrl = "https://x/$it.apk", apkSize = 1) }

    @Test fun parsesTags() {
        assertEquals(AppVersion(1, 5, 0), AppVersion.parse("v1.5.0"))
        assertEquals(AppVersion(1, 5, 0), AppVersion.parse("1.5.0"))
        assertEquals(AppVersion(1, 0, 0), AppVersion.parse("v1.0"))
        assertEquals(AppVersion(1, 6, 0, pre = 3), AppVersion.parse("v1.6.0-test3"))
        assertEquals(AppVersion(1, 6, 0, pre = 2), AppVersion.parse("1.6.0-beta.2"))
        assertNull(AppVersion.parse("v1.6.0-test"))
        assertNull(AppVersion.parse("lançamento"))
        assertNull(AppVersion.parse(""))
    }

    @Test fun comparesNumerically() {
        assertTrue(v("1.10.0") > v("1.9.9"))
        assertTrue(v("2.0.0") > v("1.99.99"))
    }

    @Test fun upToDate() {
        assertEquals(UpdateDecision.UpToDate, UpdatePolicy.decide(v("1.5.0"), rel("1.5.0", "1.4.4", "1.4.3")))
    }

    @Test fun emptyListIsUpToDate() {
        assertEquals(UpdateDecision.UpToDate, UpdatePolicy.decide(v("1.5.0"), emptyList()))
    }

    @Test fun oneBehindIsOptional() {
        val d = UpdatePolicy.decide(v("1.4.4"), rel("1.5.0", "1.4.4"))
        assertEquals(UpdateDecision.Optional(rel("1.5.0").single(), behind = 1), d)
    }

    @Test fun threeBehindIsOptional() {
        val d = UpdatePolicy.decide(v("1.4.1"), rel("1.5.0", "1.4.4", "1.4.2", "1.4.1"))
        assertTrue(d is UpdateDecision.Optional && d.behind == 3)
    }

    @Test fun fourBehindIsRequired() {
        val d = UpdatePolicy.decide(v("1.4.0"), rel("1.5.0", "1.4.4", "1.4.2", "1.4.1", "1.4.0"))
        assertTrue(d is UpdateDecision.Required && d.behind == 4 && d.latest.version == v("1.5.0"))
    }

    @Test fun ignoresOlderReleases() {
        val d = UpdatePolicy.decide(v("1.4.4"), rel("1.5.0", "1.4.4", "1.4.3", "1.4.2", "1.4.1", "1.4.0"))
        assertTrue(d is UpdateDecision.Optional && d.behind == 1)
    }

    @Test fun latestIsNewestEvenIfListUnsorted() {
        val d = UpdatePolicy.decide(v("1.4.4"), rel("1.4.5", "1.5.0", "1.4.4"))
        assertTrue(d is UpdateDecision.Optional && d.latest.version == v("1.5.0") && d.behind == 2)
    }

    @Test fun duplicateTagsCountOnce() {
        val d = UpdatePolicy.decide(v("1.4.4"), rel("1.5.0", "v1.5.0", "1.4.4"))
        assertTrue(d is UpdateDecision.Optional && d.behind == 1)
    }

    private fun noApk(tag: String) = ReleaseInfo(AppVersion.parse(tag)!!, "", apkUrl = null, apkSize = null)

    /** A mais nova sem APK (esqueceram de anexar): instala a mais nova que tem APK, e o bloqueio continua contando todas. */
    @Test fun newestWithoutApkInstallsNewestWithApk() {
        val rels = listOf(noApk("v1.9.0")) + listOf("v1.8.0", "v1.7.0", "v1.6.0").map { r ->
            ReleaseInfo(AppVersion.parse(r)!!, "", "https://g/$r.apk", 1)
        }
        val d = UpdatePolicy.decide(AppVersion(1, 5, 0), rels)
        assertTrue(d is UpdateDecision.Required)
        assertEquals(AppVersion(1, 8, 0), (d as UpdateDecision.Required).latest.version)
        assertEquals(4, d.behind)
    }

    /** Nenhuma versão nova tem APK: nunca bloqueia (não teria como sair). */
    @Test fun neverRequiredWithoutAnyApk() {
        val rels = listOf("v1.9.0", "v1.8.0", "v1.7.0", "v1.6.0").map { noApk(it) }
        assertTrue(UpdatePolicy.decide(AppVersion(1, 5, 0), rels) is UpdateDecision.Optional)
    }

    // Canal de testes: pré-releases só para quem tem o selo tester; nunca contam como "versões atrás".
    private fun pre(vararg tags: String) = tags.map { ReleaseInfo(v(it), notes = "", apkUrl = "https://x/$it.apk", apkSize = 1, prerelease = true) }

    @Test fun testBuildsSortBeforeTheirRelease() {
        assertTrue(v("1.6.0-test1") < v("1.6.0-test2"))
        assertTrue(v("1.6.0-test9") < v("1.6.0"))
        assertTrue(v("1.6.0-test1") > v("1.5.2"))
    }

    @Test fun testerGetsNewerTestBuild() {
        val d = UpdatePolicy.decide(v("1.5.2"), rel("1.5.2") + pre("1.6.0-test1"))
        assertEquals(UpdateDecision.Optional(pre("1.6.0-test1").single(), behind = 0), d)
    }

    @Test fun testBuildsNeverForceAnUpdate() {
        val d = UpdatePolicy.decide(v("1.0.0"), pre("1.1.0-test1", "1.2.0-test1", "1.3.0-test1", "1.4.0-test1"))
        assertTrue(d is UpdateDecision.Optional)
    }

    @Test fun testerOnTestBuildMovesToTheRelease() {
        val d = UpdatePolicy.decide(v("1.6.0-test3"), rel("1.6.0", "1.5.2") + pre("1.6.0-test3"))
        assertEquals(UpdateDecision.Optional(rel("1.6.0").single(), behind = 1), d)
    }

    @Test fun olderTestBuildIsIgnored() {
        assertEquals(UpdateDecision.UpToDate, UpdatePolicy.decide(v("1.6.0"), rel("1.6.0") + pre("1.6.0-test3")))
    }

    @Test fun testerOnOldStableChoosesBetweenStableAndTest() {
        // 1.5.1 instalada, 1.5.2 estável e 1.6.0-test3 publicadas: o aviso oferece as duas.
        val d = UpdatePolicy.decide(v("1.5.1"), rel("1.5.2") + pre("1.6.0-test3")) as UpdateDecision.Optional
        assertEquals(v("1.6.0-test3"), d.latest.version)
        assertEquals(v("1.5.2"), d.stable?.version)
    }

    @Test fun noChoiceWhenOnlyTheTestIsNew() {
        val d = UpdatePolicy.decide(v("1.5.2"), rel("1.5.2") + pre("1.6.0-test3")) as UpdateDecision.Optional
        assertEquals(null, d.stable)
    }
}
