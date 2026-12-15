package dev.viko.listaanimes.domain

/** Download de uma atualização, que vive no app (não na tela): sobrevive a fechar o aviso, sair do app e girar a tela. */
sealed interface DownloadState {
    data object Idle : DownloadState
    /** [total] -1 = tamanho desconhecido. */
    data class Downloading(val version: AppVersion, val done: Long, val total: Long) : DownloadState {
        val percent: Int get() = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
    }
    /** Baixado e conferido (assinatura, versão, SHA-256): só falta o Android instalar. */
    data class Ready(val version: AppVersion, val path: String) : DownloadState
    data class Failed(val version: AppVersion, val problem: ApkProblem) : DownloadState
}

sealed interface DownloadEvent {
    data class Start(val version: AppVersion) : DownloadEvent
    data class Progress(val done: Long, val total: Long) : DownloadEvent
    data class Verified(val path: String) : DownloadEvent
    data class Failed(val problem: ApkProblem) : DownloadEvent
}

object UpdateDownload {
    fun reduce(state: DownloadState, event: DownloadEvent): DownloadState = when (event) {
        is DownloadEvent.Start -> when {
            state is DownloadState.Downloading -> state
            state is DownloadState.Ready && state.version == event.version -> state
            else -> DownloadState.Downloading(event.version, 0, -1)
        }
        is DownloadEvent.Progress -> if (state is DownloadState.Downloading) state.copy(done = event.done, total = event.total) else state
        is DownloadEvent.Verified -> if (state is DownloadState.Downloading) DownloadState.Ready(state.version, event.path) else state
        is DownloadEvent.Failed -> if (state is DownloadState.Downloading) DownloadState.Failed(state.version, event.problem) else state
    }
}
