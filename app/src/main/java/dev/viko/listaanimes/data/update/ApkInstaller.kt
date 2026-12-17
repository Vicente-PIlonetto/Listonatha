package dev.viko.listaanimes.data.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import dev.viko.listaanimes.domain.ApkCheck
import dev.viko.listaanimes.domain.ApkCheckException
import dev.viko.listaanimes.domain.ApkProblem
import dev.viko.listaanimes.domain.ReleaseInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Baixa o APK da release, confere assinatura/versão/SHA-256 e entrega ao instalador do Android. */
class ApkInstaller(private val context: Context) {
    private val dir get() = File(context.cacheDir, "update")

    /** Baixa para o cache. Devolve o arquivo e o SHA-256 calculado durante o download. */
    suspend fun download(info: ReleaseInfo, onProgress: (done: Long, total: Long) -> Unit): Pair<File, String> = withContext(Dispatchers.IO) {
        val url = info.apkUrl ?: throw ApkCheckException(ApkProblem.DOWNLOAD, "release sem APK")
        dir.deleteRecursively(); dir.mkdirs()
        val file = File(dir, "Listonatha-${info.version}.apk")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            (URL(url).openConnection() as HttpURLConnection).run {
                connectTimeout = 15_000; readTimeout = 30_000
                instanceFollowRedirects = true
                try {
                    if (responseCode != 200) throw ApkCheckException(ApkProblem.DOWNLOAD, "HTTP $responseCode")
                    val total = contentLengthLong.takeIf { it > 0 } ?: info.apkSize ?: -1L
                    inputStream.use { input ->
                        file.outputStream().use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            while (true) {
                                val n = input.read(buf); if (n < 0) break
                                out.write(buf, 0, n); digest.update(buf, 0, n); done += n
                                onProgress(done, total)
                            }
                        }
                    }
                } finally { disconnect() }
            }
        } catch (e: ApkCheckException) {
            file.delete(); throw e
        } catch (e: Exception) {
            file.delete(); throw ApkCheckException(ApkProblem.DOWNLOAD, e.message ?: "download")
        }
        file to digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Confere o APK baixado; se não passar, apaga o arquivo. */
    fun verify(file: File, fileSha256: String, info: ReleaseInfo): Result<Unit> {
        val pm = context.packageManager
        val apk = archiveInfo(pm, file.path)
        val mine = pm.getPackageInfo(context.packageName, signingFlag())
        val result = if (apk == null || apk.packageName != context.packageName) {
            Result.failure(ApkCheckException(ApkProblem.SIGNATURE, "não é o Listonatha"))
        } else ApkCheck.verdict(
            expectedCertSha256 = certs(mine), apkCertSha256 = certs(apk),
            installedCode = versionCode(mine), apkCode = versionCode(apk),
            expectedSha256 = ApkCheck.sha256FromNotes(info.notes), fileSha256 = fileSha256,
        )
        if (result.isFailure) file.delete()
        return result
    }

    /** O Android só deixa instalar se o usuário liberou "instalar apps desconhecidos" para o Listonatha. */
    fun canInstall(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission() {
        context.startActivity(
            Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Abre a confirmação do sistema; o app fecha e reabre já atualizado. */
    fun install(file: File) {
        InstallEvents.failure.value = null
        InstallEvents.lastFile = file
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("base.apk", 0, file.length()).use { out -> file.inputStream().use { it.copyTo(out) }; session.fsync(out) }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            val pi = PendingIntent.getBroadcast(context, id, Intent(context, InstallResultReceiver::class.java), flags)
            session.commit(pi.intentSender)
        }
    }

    @Suppress("DEPRECATION")
    private fun signingFlag() = if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    private fun archiveInfo(pm: PackageManager, path: String): PackageInfo? =
        if (Build.VERSION.SDK_INT >= 33) pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(signingFlag().toLong()))
        else @Suppress("DEPRECATION") pm.getPackageArchiveInfo(path, signingFlag())

    @Suppress("DEPRECATION")
    private fun certs(info: PackageInfo): Set<String> {
        val sigs = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.let { if (it.hasMultipleSigners()) it.apkContentsSigners else it.signingCertificateHistory } else info.signatures
        val md = MessageDigest.getInstance("SHA-256")
        return sigs.orEmpty().map { s -> md.digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }.toSet()
    }

    @Suppress("DEPRECATION")
    private fun versionCode(info: PackageInfo): Long = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
}

/** O que o instalador do Android respondeu depois do commit (a tela de atualização mostra a falha). */
object InstallEvents {
    val failure = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    @Volatile var lastFile: File? = null

    /**
     * Plano B: abre o APK no instalador padrão do sistema (o mesmo de tocar no arquivo baixado).
     * Funciona em lançadores que bloqueiam a confirmação vinda da sessão (alguns MIUI).
     */
    fun openWithSystemInstaller(context: Context): Boolean = runCatching {
        val f = lastFile?.takeIf { it.exists() } ?: return false
        val uri = androidx.core.content.FileProvider.getUriForFile(context, context.packageName + ".arquivos", f)
        context.startActivity(
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)
}

/**
 * Resposta do instalador. Antes só tratava "pedir confirmação" e o resto sumia em silêncio:
 * quem tinha a confirmação bloqueada (ou uma falha) via o botão não fazer nada.
 */
class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else intent.getParcelableExtra(Intent.EXTRA_INTENT)
                val opened = confirm != null && runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
                if (!opened && !InstallEvents.openWithSystemInstaller(context)) {
                    InstallEvents.failure.value = dev.viko.listaanimes.i18n.t("O Android não abriu a confirmação da instalação. Baixe pela página de versões e instale o arquivo.")
                }
            }
            PackageInstaller.STATUS_SUCCESS -> InstallEvents.failure.value = null
            PackageInstaller.STATUS_FAILURE_ABORTED -> {} // a pessoa cancelou
            else -> {
                // Falhou pela sessão: tenta o instalador padrão antes de desistir.
                if (!InstallEvents.openWithSystemInstaller(context)) {
                    val detail = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                    InstallEvents.failure.value = dev.viko.listaanimes.i18n.t("A instalação falhou ({0}). Baixe pela página de versões e instale o arquivo.", detail.ifBlank { status.toString() })
                }
            }
        }
    }
}
