package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.db.ProgressEvent
import dev.viko.listaanimes.domain.ListEntry

/** Grava no histórico cada mudança de episódio/capítulo feita no app, marcada com a conta ativa. */
class ProgressRecorder(
    private val db: AppDatabase,
    private val viewerId: suspend () -> Int?,
    private val now: () -> Long,
) {
    suspend fun record(previous: ListEntry?, next: ListEntry) {
        val from = previous?.progress ?: 0
        if (from == next.progress) return
        val account = viewerId() ?: return
        db.progressEvents().insert(ProgressEvent(accountId = account, mediaId = next.mediaId, kind = next.kind, from = from, to = next.progress, at = now()))
    }
}
