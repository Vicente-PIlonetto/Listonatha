package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class UpdateDownloadTest {
    private val v = AppVersion(1, 6, 0)

    @Test fun startFromIdleDownloads() =
        assertEquals(DownloadState.Downloading(v, 0, -1), UpdateDownload.reduce(DownloadState.Idle, DownloadEvent.Start(v)))

    /** Tocar em "Atualizar" de novo no meio do download não começa outro. */
    @Test fun startWhileDownloadingIsIgnored() {
        val s = DownloadState.Downloading(v, 500, 1000)
        assertSame(s, UpdateDownload.reduce(s, DownloadEvent.Start(v)))
    }

    @Test fun progressUpdatesBytes() {
        val s = UpdateDownload.reduce(DownloadState.Downloading(v, 0, -1), DownloadEvent.Progress(250, 1000))
        assertEquals(DownloadState.Downloading(v, 250, 1000), s)
        assertEquals(25, (s as DownloadState.Downloading).percent)
    }

    /** Progresso atrasado depois de terminar/falhar não ressuscita o download. */
    @Test fun lateProgressIsIgnored() {
        val failed = DownloadState.Failed(v, ApkProblem.DOWNLOAD)
        assertSame(failed, UpdateDownload.reduce(failed, DownloadEvent.Progress(10, 100)))
    }

    @Test fun verifiedWaitsForInstall() =
        assertEquals(DownloadState.Ready(v, "/c/a.apk"), UpdateDownload.reduce(DownloadState.Downloading(v, 9, 9), DownloadEvent.Verified("/c/a.apk")))

    /** Arquivo reprovado na conferência: falha, nunca fica pronto para instalar. */
    @Test fun failedVerificationNeverReady() =
        assertEquals(DownloadState.Failed(v, ApkProblem.SIGNATURE), UpdateDownload.reduce(DownloadState.Downloading(v, 9, 9), DownloadEvent.Failed(ApkProblem.SIGNATURE)))

    @Test fun retryAfterFailure() =
        assertEquals(DownloadState.Downloading(v, 0, -1), UpdateDownload.reduce(DownloadState.Failed(v, ApkProblem.DOWNLOAD), DownloadEvent.Start(v)))

    /** Já baixado e conferido: "Atualizar" reabre a instalação sem baixar de novo. */
    @Test fun startWhenReadyKeepsFile() {
        val ready = DownloadState.Ready(v, "/c/a.apk")
        assertSame(ready, UpdateDownload.reduce(ready, DownloadEvent.Start(v)))
    }

    /** Versão nova saiu depois do download: baixa a nova. */
    @Test fun startNewerVersionWhenReadyDownloadsAgain() =
        assertEquals(DownloadState.Downloading(AppVersion(1, 6, 1), 0, -1), UpdateDownload.reduce(DownloadState.Ready(v, "/c/a.apk"), DownloadEvent.Start(AppVersion(1, 6, 1))))
}
