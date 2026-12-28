package dev.viko.listaanimes.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Listas de curadoria (#111): título, descrição, ordem, nota por obra, animes e mangás misturados.
 * Ficam só no aparelho, por conta, e vão no backup. Cada obra guarda um retrato (título, capa, tamanho)
 * para a lista abrir sem internet, mesmo com obras que não estão na lista do AniList.
 */
@Serializable
data class CuratedItem(
    val mediaId: Int,
    val kind: MediaKind,
    val titleRomaji: String? = null,
    val titleEnglish: String? = null,
    val titleNative: String? = null,
    val cover: String? = null,
    val coverColor: String? = null,
    val format: String? = null,
    val isAdult: Boolean = false,
    val note: String = "",
)

/** Como as listas separam as obras; conteúdo adulto (anime ou mangá) fica à parte. */
enum class TitleGroup { ANIME, MANGA, HENTAI }

/** Capa escolhida: foto da galeria (arquivo no aparelho) ou capa/banner de uma obra (URL). */
@Serializable
data class ListCover(val galleryFile: String? = null, val url: String? = null, val mediaId: Int? = null)

@Serializable
data class CuratedList(
    val id: String,
    val title: String,
    val description: String = "",
    /** Com números 1, 2, 3… (ranking) ou sem. */
    val ranked: Boolean = false,
    /** Exibição em grade (senão, linhas). */
    val grid: Boolean = false,
    val items: List<CuratedItem> = emptyList(),
    val cover: ListCover? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

/** Tudo o que a conta guarda: as listas de curadoria e as capas das listas personalizadas do AniList (#145). */
@Serializable
data class Curation(
    val lists: List<CuratedList> = emptyList(),
    /** Chave: [customListKey]. */
    val customListCovers: Map<String, ListCover> = emptyMap(),
) {
    fun list(id: String) = lists.firstOrNull { it.id == id }
}

/** Lugar de uma linha na tela durante o arraste: [index] na lista, topo e altura em pixels. */
data class DragSlot(val index: Int, val offset: Int, val size: Int)

object CurationRules {
    const val TITLE_MAX = 80
    const val DESCRIPTION_MAX = 2000
    const val NOTE_MAX = 500

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }
    fun encode(c: Curation): String = json.encodeToString(Curation.serializer(), c)
    /** Texto ilegível vira coleção vazia em vez de travar o app. */
    fun decode(text: String?): Curation = text?.let { runCatching { json.decodeFromString(Curation.serializer(), it) }.getOrNull() } ?: Curation()

    fun customListKey(kind: MediaKind, name: String) = "${kind.name}:$name"

    /** Imagem de um conector personalizado (#151): fica no mesmo mapa das capas, por conta, e vai no backup. */
    fun connectorKey(name: String) = "CONNECTOR:${name.lowercase()}"

    fun create(c: Curation, id: String, title: String, description: String, now: Long): Curation =
        c.copy(lists = c.lists + CuratedList(id, title.trim().take(TITLE_MAX), description.trim().take(DESCRIPTION_MAX), createdAt = now, updatedAt = now))

    fun update(c: Curation, id: String, now: Long, change: (CuratedList) -> CuratedList): Curation =
        c.copy(lists = c.lists.map { if (it.id == id) change(it).copy(updatedAt = now) else it })

    fun delete(c: Curation, id: String): Curation = c.copy(lists = c.lists.filterNot { it.id == id })

    fun edit(l: CuratedList, title: String, description: String, ranked: Boolean): CuratedList =
        l.copy(title = title.trim().take(TITLE_MAX).ifBlank { l.title }, description = description.trim().take(DESCRIPTION_MAX), ranked = ranked)

    /** Adiciona no fim; a mesma obra não entra duas vezes (o retrato é atualizado). */
    fun add(l: CuratedList, item: CuratedItem): CuratedList {
        val i = l.items.indexOfFirst { it.mediaId == item.mediaId }
        return if (i >= 0) l.copy(items = l.items.toMutableList().apply { this[i] = item.copy(note = this[i].note) })
        else l.copy(items = l.items + item)
    }

    fun remove(l: CuratedList, mediaId: Int): CuratedList = l.copy(items = l.items.filterNot { it.mediaId == mediaId })

    /** Move o item de [from] para [to] (posições na lista); fora dos limites não muda nada. */
    fun move(l: CuratedList, from: Int, to: Int): CuratedList {
        if (from !in l.items.indices || to !in l.items.indices || from == to) return l
        val m = l.items.toMutableList()
        m.add(to, m.removeAt(from))
        return l.copy(items = m)
    }

    /**
     * Para onde vai a linha [from] com o topo em [top]: a última vizinha cujo meio ela já cobriu. Compara a borda que
     * avança (e não o centro) para linhas de alturas diferentes não ficarem trocando de lugar com o dedo parado.
     */
    fun dragTarget(slots: List<DragSlot>, from: Int, top: Float, size: Int): Int {
        fun mid(s: DragSlot) = s.offset + s.size / 2f
        return slots.filter { it.index > from && top + size > mid(it) }.maxOfOrNull { it.index }
            ?: slots.filter { it.index < from && top < mid(it) }.minOfOrNull { it.index }
            ?: from
    }

    /** Linhas todas da mesma altura: a posição mais perto de [top]. */
    fun slot(top: Float, row: Float, count: Int): Int = Math.round(top / row).coerceIn(0, count - 1)

    fun setNote(l: CuratedList, mediaId: Int, note: String): CuratedList =
        l.copy(items = l.items.map { if (it.mediaId == mediaId) it.copy(note = note.trim().take(NOTE_MAX)) else it })

    /** Número mostrado ao lado da obra: 1, 2, 3… em ranking; null sem ranking. */
    fun rank(l: CuratedList, index: Int): Int? = if (l.ranked && index in l.items.indices) index + 1 else null

    /** "12 de 20 concluídas": quantas obras da lista estão como completas na lista da conta. */
    fun progress(l: CuratedList, completedIds: Set<Int>): Pair<Int, Int> = l.items.count { it.mediaId in completedIds } to l.items.size

    private fun plain(t: String) = java.text.Normalizer.normalize(t.lowercase(), java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

    fun groupOf(kind: MediaKind, adult: Boolean): TitleGroup = if (adult) TitleGroup.HENTAI else if (kind == MediaKind.ANIME) TitleGroup.ANIME else TitleGroup.MANGA

    /** Os tipos que a lista tem, na ordem das abas. */
    fun groups(l: CuratedList): List<TitleGroup> = l.items.map { groupOf(it.kind, it.isAdult) }.distinct().sorted()

    /** Obras para adicionar: as da pessoa que combinam com a busca e, depois, as que o AniList achou. */
    fun candidates(query: String, mine: List<Media>, found: List<Media>): List<Media> {
        val words = plain(query).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return mine
        val own = mine.filter { m -> plain(listOfNotNull(m.titleRomaji, m.titleEnglish, m.titleNative).joinToString(" ")).let { t -> words.all { it in t } } }
        return (own + found).distinctBy { it.id }
    }

    /** Retrato de uma obra para guardar na lista. */
    fun snapshot(m: Media): CuratedItem = CuratedItem(
        mediaId = m.id, kind = m.kind, titleRomaji = m.titleRomaji, titleEnglish = m.titleEnglish, titleNative = m.titleNative,
        cover = m.coverLarge ?: m.coverMedium, coverColor = m.coverColor, format = m.format, isAdult = m.isAdult,
    )

    fun title(item: CuratedItem, lang: TitleLanguage): String = when (lang) {
        TitleLanguage.ROMAJI -> item.titleRomaji ?: item.titleEnglish ?: item.titleNative
        TitleLanguage.ENGLISH -> item.titleEnglish ?: item.titleRomaji ?: item.titleNative
        TitleLanguage.NATIVE -> item.titleNative ?: item.titleRomaji ?: item.titleEnglish
    } ?: "#${item.mediaId}"
}
