package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Só instala um APK com a mesma assinatura, versão maior e (se publicado) o mesmo SHA-256. */
class ApkCheckTest {
    private val cert = setOf("c551cd79")
    private val hash = "a".repeat(64)

    @Test fun acceptsMatchingApk() {
        assertTrue(ApkCheck.verdict(cert, cert, installedCode = 11, apkCode = 12, expectedSha256 = hash, fileSha256 = hash).isSuccess)
    }

    @Test fun rejectsOtherCertificate() {
        val r = ApkCheck.verdict(cert, setOf("deadbeef"), 11, 12, null, hash)
        assertEquals(ApkProblem.SIGNATURE, (r.exceptionOrNull() as ApkCheckException).problem)
    }

    @Test fun rejectsUnsignedApk() {
        val r = ApkCheck.verdict(cert, emptySet(), 11, 12, null, hash)
        assertEquals(ApkProblem.SIGNATURE, (r.exceptionOrNull() as ApkCheckException).problem)
    }

    @Test fun rejectsLowerOrEqualVersionCode() {
        assertEquals(ApkProblem.VERSION, (ApkCheck.verdict(cert, cert, 12, 12, null, hash).exceptionOrNull() as ApkCheckException).problem)
        assertEquals(ApkProblem.VERSION, (ApkCheck.verdict(cert, cert, 12, 11, null, hash).exceptionOrNull() as ApkCheckException).problem)
    }

    @Test fun rejectsChecksumMismatch() {
        val r = ApkCheck.verdict(cert, cert, 11, 12, expectedSha256 = "b".repeat(64), fileSha256 = hash)
        assertEquals(ApkProblem.CHECKSUM, (r.exceptionOrNull() as ApkCheckException).problem)
    }

    @Test fun checksumComparisonIgnoresCase() {
        assertTrue(ApkCheck.verdict(cert, cert, 11, 12, "A".repeat(64), hash).isSuccess)
    }

    @Test fun acceptsWhenNoChecksumPublished() {
        assertTrue(ApkCheck.verdict(cert, cert, 11, 12, expectedSha256 = null, fileSha256 = hash).isSuccess)
    }

    @Test fun readsChecksumLine() {
        assertEquals(hash, ApkCheck.sha256FromNotes("## Novidades\n- coisa\n\nSHA-256: $hash\n"))
        assertEquals(hash, ApkCheck.sha256FromNotes("sha256: `${hash.uppercase()}`"))
        assertNull(ApkCheck.sha256FromNotes("sem hash aqui"))
        assertNull(ApkCheck.sha256FromNotes("SHA-256: curto"))
    }
}
