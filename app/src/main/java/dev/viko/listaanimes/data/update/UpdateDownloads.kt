package dev.viko.listaanimes.data.update

import android.content.Context
import dev.viko.listaanimes.data.sync.Notifier
import dev.viko.listaanimes.domain.ApkCheckException
import dev.viko.listaanimes.domain.ApkProblem
import dev.viko.listaanimes.domain.DownloadEvent
import dev.viko.listaanimes.domain.DownloadState
import dev.viko.listaanimes.domain.ReleaseInfo
import dev.viko.listaanimes.domain.UpdateDownload
import dev.viko.listaanimes.i18n.t
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * Download da atualização no escopo do app: continua com o aviso fechado, o app em segundo plano ou a tela girada.
 * Progresso na tela e numa notificação; pronto e conferido, a instalação abre na hora (app na frente) ou pela notificação.
 */
class UpdateDownloads(private val context: Context, private val scope: CoroutineScope) {
    private val installer = ApkInstaller(context)
    private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
    val state: StateFlow<DownloadState> = _state
    /** Arquivo cuja instalação já foi aberta: voltar ao app não abre de novo sozinho. */
    @Volatile private var promptedPath: String? = null

    private fun send(e: DownloadEvent) = _state.update { UpdateDownload.reduce(it, e) }

    fun canInstall() = installer.canInstall()
    fun openInstallPermission() = installer.openInstallPermission()

    @Synchronized
    fun start(release: ReleaseInfo) {
        val before = _state.value
        send(DownloadEvent.Start(release.version))
        val now = _state.value
        if (now is DownloadState.Ready) { installNow(); return }
        if (before is DownloadState.Downloading || now !is DownloadState.Downloading) return
        val version = release.version.toString()
        Notifier.updateProgress(context, version, null)
        scope.launch {
            var shown = -1
            runCatching {
                val (file, sha) = installer.download(release) { done, total ->
                    send(DownloadEvent.Progress(done, total))
                    val pct = (_state.value as? DownloadState.Downloading)?.takeIf { total > 0 }?.percent
                    // Notificação só a cada 5%: o Android limita atualizações seguidas.
                    if (pct != null && pct / 5 != shown / 5) { shown = pct; Notifier.updateProgress(context, version, pct) }
                }
                installer.verify(file, sha, release).getOrThrow()
                file
            }.onSuccess { file ->
                send(DownloadEvent.Verified(file.path))
                Notifier.updateReady(context, version)
            }.onFailure { e ->
                val problem = (e as? ApkCheckException)?.problem ?: ApkProblem.DOWNLOAD
                send(DownloadEvent.Failed(problem))
                Notifier.updateFailed(context, version, failureText(problem))
            }
        }
    }

    /** Abre a confirmação do Android para o arquivo pronto. */
    fun installNow() {
        val s = _state.value as? DownloadState.Ready ?: return
        promptedPath = s.path
        Notifier.clearUpdate(context)
        scope.launch { runCatching { installer.install(File(s.path)) } }
    }

    /** App voltou para a frente com o arquivo pronto em segundo plano: abre a instalação uma vez. */
    fun installIfPending() {
        val s = _state.value as? DownloadState.Ready ?: return
        if (promptedPath != s.path) installNow()
    }

    companion object {
        fun failureText(problem: ApkProblem): String = when (problem) {
            ApkProblem.SIGNATURE -> t("O arquivo baixado não tem a assinatura do Listonatha. Nada foi instalado.")
            ApkProblem.VERSION -> t("O arquivo baixado não é mais novo que esta versão. Nada foi instalado.")
            ApkProblem.CHECKSUM -> t("O arquivo baixado está corrompido. Nada foi instalado.")
            ApkProblem.DOWNLOAD -> t("Não foi possível baixar a atualização. Verifique a conexão e tente de novo.")
        }
    }
}
