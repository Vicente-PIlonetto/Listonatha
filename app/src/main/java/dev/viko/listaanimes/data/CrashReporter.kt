package dev.viko.listaanimes.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import dev.viko.listaanimes.BuildConfig
import dev.viko.listaanimes.domain.CrashReport
import java.io.File

/**
 * Guarda o último crash num arquivo e monta o email do relatório de erros.
 * O endereço vem do local.properties (REPORT_EMAIL), fora do repositório; sem ele, a pessoa escolhe para quem mandar.
 */
object CrashReporter {
    private fun dir(c: Context) = File(c.filesDir, "crash").apply { mkdirs() }
    private fun last(c: Context) = File(dir(c), "last.txt")

    /** Chamado no App.onCreate: grava o crash e deixa o Android seguir (fecha o app como sempre). */
    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val stack = android.util.Log.getStackTraceString(error)
                val text = CrashReport.crashText(java.time.LocalDateTime.now().withNano(0).toString(), thread.name, stack)
                last(app).writeText(text)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Crash da última vez que ainda não foi enviado nem dispensado. */
    fun pending(context: Context): String? = last(context).takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }

    fun dismiss(context: Context) { last(context).delete() }

    /** Registro recente deste processo (o Android só deixa ler o do próprio app). */
    private fun logcat(): String = runCatching {
        val p = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-t", "500", "--pid", android.os.Process.myPid().toString()))
        p.inputStream.bufferedReader().use { it.readText() }
    }.getOrDefault("")

    /**
     * Abre o app de email com o relatório: o resumo no texto e tudo (crash + registro) no anexo.
     * Devolve false quando não há app de email.
     */
    fun send(context: Context, info: CrashReport.Info, crash: String?, note: String = ""): Boolean {
        val body = CrashReport.body(info, crash, note)
        val file = File(File(context.cacheDir, "relatorio").apply { mkdirs() }, "relatorio-listonatha.txt")
        file.writeText(body + "\n\n--- registro ---\n" + logcat())
        val uri: Uri = FileProvider.getUriForFile(context, context.packageName + ".arquivos", file)
        val to = BuildConfig.REPORT_EMAIL.takeIf { it.isNotBlank() }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            to?.let { putExtra(Intent.EXTRA_EMAIL, arrayOf(it)) }
            putExtra(Intent.EXTRA_SUBJECT, CrashReport.subject(info.appVersion, crash != null))
            putExtra(Intent.EXTRA_TEXT, CrashReport.clip(body))
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // Sem isto o menu de compartilhar não repassa a permissão do anexo.
            clipData = android.content.ClipData.newRawUri("", uri)
        }
        // O "selector" de mailto deixava o menu do MIUI vazio: procura os apps de email e manda direto para eles.
        val emailApps = runCatching {
            context.packageManager.queryIntentActivities(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0)
                .map { it.activityInfo.packageName }.distinct()
        }.getOrDefault(emptyList())
        val targets = emailApps.map { Intent(send).setPackage(it) }
        val launch = when (targets.size) {
            0 -> Intent.createChooser(send, null)
            1 -> targets[0]
            else -> Intent.createChooser(targets[0], null).putExtra(Intent.EXTRA_INITIAL_INTENTS, targets.drop(1).toTypedArray())
        }
        return runCatching {
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }.isSuccess
    }

    fun info(context: Context, theme: String, accent: String, user: String?): CrashReport.Info = CrashReport.Info(
        appVersion = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        android = Build.VERSION.RELEASE ?: "?",
        sdk = Build.VERSION.SDK_INT,
        device = "${Build.MANUFACTURER} ${Build.MODEL}",
        language = dev.viko.listaanimes.i18n.I18n.lang.tag,
        theme = theme, accent = accent, user = user,
    )
}
