package dev.viko.listaanimes.domain

enum class ApkProblem { SIGNATURE, VERSION, CHECKSUM, DOWNLOAD }

class ApkCheckException(val problem: ApkProblem, message: String) : Exception(message)

/** Regras para aceitar um APK baixado antes de entregar ao instalador do Android. */
object ApkCheck {
    private val sha = Regex("""sha-?256\s*:\s*`?([0-9a-f]{64})`?""", RegexOption.IGNORE_CASE)

    /** Linha `SHA-256: <hex>` nas notas da release, se houver. */
    fun sha256FromNotes(notes: String): String? = sha.find(notes)?.groupValues?.get(1)?.lowercase()

    fun verdict(
        expectedCertSha256: Set<String>,
        apkCertSha256: Set<String>,
        installedCode: Long,
        apkCode: Long,
        expectedSha256: String?,
        fileSha256: String,
    ): Result<Unit> = when {
        apkCertSha256.isEmpty() || apkCertSha256 != expectedCertSha256 ->
            Result.failure(ApkCheckException(ApkProblem.SIGNATURE, "certificado diferente"))
        apkCode <= installedCode ->
            Result.failure(ApkCheckException(ApkProblem.VERSION, "versionCode $apkCode não é maior que $installedCode"))
        expectedSha256 != null && !expectedSha256.equals(fileSha256, ignoreCase = true) ->
            Result.failure(ApkCheckException(ApkProblem.CHECKSUM, "SHA-256 não confere"))
        else -> Result.success(Unit)
    }
}
