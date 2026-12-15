package dev.viko.listaanimes.data.repo

import androidx.room.withTransaction
import dev.viko.listaanimes.data.db.AccountStash
import dev.viko.listaanimes.data.db.AppDatabase
import dev.viko.listaanimes.data.db.PendingChange
import dev.viko.listaanimes.data.db.ReviewDraft
import dev.viko.listaanimes.data.db.SpecialScore
import dev.viko.listaanimes.data.settings.SettingsRepository
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * Dados que só existem no aparelho (notas especiais, rascunhos, fila de envio, estilo do perfil),
 * separados por conta. As tabelas normais guardam só os da conta ativa; os das outras ficam em
 * `account_stash` até a conta entrar de novo. O histórico de progresso já tem a conta em cada linha.
 */
class AccountData(private val db: AppDatabase, private val settings: SettingsRepository) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Troca a conta ativa de [from] para [to]: guarda os dados de [from], limpa o cache do AniList e devolve os de [to]. */
    suspend fun switch(from: Int?, to: Int) {
        if (from == to) return
        val scoped = settings.takeAccountScoped()
        var restoredSettings = emptyMap<String, String>()
        db.withTransaction {
            if (from != null) park(from, scoped)
            clearActive()
            restoredSettings = restore(to)
        }
        settings.putAccountScoped(restoredSettings)
    }

    suspend fun hasUnsent(): Boolean = db.pending().all().isNotEmpty()

    private suspend fun park(account: Int, scoped: Map<String, String>) {
        val stash = db.stash()
        stash.upsert(AccountStash(account, SPECIALS, json.encodeToString(ListSerializer(SpecialScore.serializer()), db.specials().all())))
        stash.upsert(AccountStash(account, DRAFTS, json.encodeToString(ListSerializer(ReviewDraft.serializer()), db.drafts().all())))
        stash.upsert(AccountStash(account, PENDING, json.encodeToString(ListSerializer(PendingChange.serializer()), db.pending().all())))
        stash.upsert(AccountStash(account, SETTINGS, json.encodeToString(settingsSerializer, scoped)))
    }

    private fun clearActive() {
        val w = db.openHelper.writableDatabase
        listOf("media", "list_entry", "review", "airing", "cache_blob", "notified_episode", "special_score", "review_draft", "pending_change")
            .forEach { w.execSQL("DELETE FROM `$it`") }
    }

    private suspend fun restore(account: Int): Map<String, String> {
        val stash = db.stash()
        stash.get(account, SPECIALS)?.let { db.specials().insertAll(json.decodeFromString(ListSerializer(SpecialScore.serializer()), it.json)) }
        stash.get(account, DRAFTS)?.let { s -> json.decodeFromString(ListSerializer(ReviewDraft.serializer()), s.json).forEach { db.drafts().upsert(it) } }
        // A fila volta na ordem original; seq novo para não colidir com nada.
        stash.get(account, PENDING)?.let { s -> json.decodeFromString(ListSerializer(PendingChange.serializer()), s.json).sortedBy { it.seq }.forEach { db.pending().insert(it.copy(seq = 0)) } }
        val scoped = stash.get(account, SETTINGS)?.let { json.decodeFromString(settingsSerializer, it.json) }.orEmpty()
        stash.delete(account)
        return scoped
    }

    private companion object {
        const val SPECIALS = "specials"
        const val DRAFTS = "drafts"
        const val PENDING = "pending"
        const val SETTINGS = "settings"
        val settingsSerializer = MapSerializer(String.serializer(), String.serializer())
    }
}
