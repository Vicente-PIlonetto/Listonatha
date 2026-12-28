package dev.viko.listaanimes.data.repo

import android.content.Context
import dev.viko.listaanimes.data.settings.SettingsRepository
import dev.viko.listaanimes.domain.CuratedList
import dev.viko.listaanimes.domain.Curation
import dev.viko.listaanimes.domain.CurationRules
import dev.viko.listaanimes.domain.ListCover
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.util.UUID

/**
 * Listas de curadoria e capas de listas (#111, #145). Os dados ficam nas configurações por conta
 * (trocar de conta guarda e devolve junto com o resto); as fotos da galeria ficam em
 * files/curation/<conta>/, então uma conta nunca vê as fotos da outra.
 */
class CurationRepository(
    private val context: Context,
    private val settings: SettingsRepository,
    private val lists: ListRepository,
    private val now: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    val curation: Flow<Curation> = settings.curation

    /** Obras completas da conta, para o "12 de 20 concluídas". */
    val completedIds: Flow<Set<Int>> = lists.observeAll().map { rows ->
        rows.filter { it.entry.status == ListStatus.COMPLETED || it.entry.status == ListStatus.REPEATING }.map { it.entry.mediaId }.toSet()
    }

    /** Minhas notas por obra: valor de 0 a 100 e a posição da nota especial, se houver. Só quem tem nota. */
    val scores: Flow<Map<Int, Pair<Int, Int?>>> = lists.observeAll().map { rows ->
        rows.filter { it.entry.scoreRaw > 0 }.associate { it.entry.mediaId to (it.entry.scoreRaw to it.special?.position) }
    }

    suspend fun create(title: String, description: String): String {
        val id = UUID.randomUUID().toString()
        settings.editCuration { CurationRules.create(it, id, title, description, now()) }
        return id
    }

    suspend fun edit(id: String, change: (CuratedList) -> CuratedList) = settings.editCuration { CurationRules.update(it, id, now(), change) }

    suspend fun delete(id: String) {
        var cover: ListCover? = null
        settings.editCuration { c -> cover = c.list(id)?.cover; CurationRules.delete(c, id) }
        cover?.galleryFile?.let { name -> dir()?.let { File(it, name).delete() } }
    }

    suspend fun add(id: String, media: Media) = edit(id) { CurationRules.add(it, CurationRules.snapshot(media)) }

    // ---------------- Capas ----------------

    /** Pasta das fotos da conta ativa (null sem conta). */
    suspend fun dir(): File? = settings.viewerIdNow()?.let { File(context.filesDir, "curation/$it").apply { mkdirs() } }

    /** Arquivo novo para receber o recorte de uma foto da galeria. */
    suspend fun newCoverFile(): File? = dir()?.let { File(it, "${UUID.randomUUID()}.jpg") }

    fun coverFile(account: Int, name: String) = File(context.filesDir, "curation/$account/$name")

    suspend fun setListCover(id: String, cover: ListCover?) {
        var old: ListCover? = null
        edit(id) { l -> old = l.cover; l.copy(cover = cover) }
        dropFile(old, cover)
    }

    suspend fun setCustomListCover(kind: MediaKind, name: String, cover: ListCover?) {
        val key = CurationRules.customListKey(kind, name)
        var old: ListCover? = null
        settings.editCuration { c ->
            old = c.customListCovers[key]
            c.copy(customListCovers = if (cover == null) c.customListCovers - key else c.customListCovers + (key to cover))
        }
        dropFile(old, cover)
    }

    suspend fun setConnectorImage(name: String, cover: ListCover?) = setCover(CurationRules.connectorKey(name), cover)

    /** Conector renomeado ou apagado: a imagem segue o nome novo ou sai junto. */
    suspend fun moveConnectorImage(old: String, new: String?) {
        if (new != null && old.equals(new, true)) return
        val from = CurationRules.connectorKey(old)
        var dropped: ListCover? = null
        settings.editCuration { c ->
            val cover = c.customListCovers[from] ?: return@editCuration c
            if (new == null) dropped = cover
            c.copy(customListCovers = (c.customListCovers - from) + (new?.let { mapOf(CurationRules.connectorKey(it) to cover) } ?: emptyMap()))
        }
        dropFile(dropped, null)
    }

    private suspend fun setCover(key: String, cover: ListCover?) {
        var old: ListCover? = null
        settings.editCuration { c ->
            old = c.customListCovers[key]
            c.copy(customListCovers = if (cover == null) c.customListCovers - key else c.customListCovers + (key to cover))
        }
        dropFile(old, cover)
    }

    /** Lista personalizada renomeada ou apagada no app: a capa segue o nome novo ou sai junto. */
    suspend fun moveCustomListCover(kind: MediaKind, old: String, new: String?) {
        val from = CurationRules.customListKey(kind, old)
        var dropped: ListCover? = null
        settings.editCuration { c ->
            val cover = c.customListCovers[from] ?: return@editCuration c
            if (new == null) dropped = cover
            c.copy(customListCovers = (c.customListCovers - from) + (new?.let { mapOf(CurationRules.customListKey(kind, it) to cover) } ?: emptyMap()))
        }
        dropFile(dropped, null)
    }

    private suspend fun dropFile(old: ListCover?, new: ListCover?) {
        val name = old?.galleryFile ?: return
        if (name != new?.galleryFile) dir()?.let { File(it, name).delete() }
    }

    /** Fotos da galeria em uso pela conta ativa, para o backup e a exportação. */
    suspend fun galleryFiles(): Map<String, File> {
        val d = dir() ?: return emptyMap()
        val c = settings.curation.first()
        val names = (c.lists.mapNotNull { it.cover?.galleryFile } + c.customListCovers.values.mapNotNull { it.galleryFile }).toSet()
        return names.associateWith { File(d, it) }.filterValues { it.exists() }
    }
}
