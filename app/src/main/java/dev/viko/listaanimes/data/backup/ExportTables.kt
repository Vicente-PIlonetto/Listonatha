package dev.viko.listaanimes.data.backup

import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.db.ListActivityEntity
import dev.viko.listaanimes.data.db.ProgressEvent
import dev.viko.listaanimes.data.db.ReviewWithMedia
import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.FavCharacter
import dev.viko.listaanimes.data.repo.Profile
import dev.viko.listaanimes.domain.Csv
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.score.Scores
import dev.viko.listaanimes.domain.score.ScoreSystem
import dev.viko.listaanimes.domain.score.SpecialGrade
import java.time.ZoneId

/**
 * As tabelas da exportação completa (estilo Letterboxd). Cabeçalhos em inglês e valores crus
 * (status do AniList, datas ISO) para abrir em qualquer planilha e servir para importar em outros serviços.
 */
object ExportTables {
    private fun url(kind: MediaKind, id: Int) = "https://anilist.co/${if (kind == MediaKind.ANIME) "anime" else "manga"}/$id"

    fun entries(kind: MediaKind, rows: List<EntryWithMedia>, system: ScoreSystem, zone: ZoneId): String {
        val manga = kind == MediaKind.MANGA
        val header = listOf("anilist_id", "title_romaji", "title_english", "title_native", "format", "status", "progress") +
            (if (manga) listOf("progress_volumes", "chapters", "volumes") else listOf("episodes")) +
            listOf("score_100", "score", "special_grade", "repeats", "started", "finished", "notes", "private", "custom_lists", "updated_at", "url")
        val body = rows.filter { it.entry.kind == kind }.sortedBy { (it.media?.titleRomaji ?: "").lowercase() }.map { r ->
            val e = r.entry; val m = r.media
            listOf<Any?>(e.mediaId, m?.titleRomaji, m?.titleEnglish, m?.titleNative, m?.format, e.status.name, e.progress) +
                (if (manga) listOf(e.progressVolumes, m?.chapters, m?.volumes) else listOf(m?.episodes)) +
                listOf(
                    e.scoreRaw.takeIf { it > 0 },
                    if (e.scoreRaw > 0) Scores.text(e.scoreRaw, system, r.special?.position) else "",
                    r.special?.position?.let { SpecialGrade.fromPosition(it)?.label },
                    e.repeat, Csv.date(e.startedAt), Csv.date(e.completedAt), e.notes, e.isPrivate,
                    e.customLists.orEmpty().joinToString("; "), Csv.time(e.updatedAt, zone), url(kind, e.mediaId),
                )
        }
        return Csv.table(header, body)
    }

    /**
     * Diário: o que o app registrou ao mudar o progresso (fonte "app") e o histórico de atividades
     * do AniList baixado para a Retrospectiva (fonte "anilist"), do mais recente para o mais antigo.
     */
    fun diary(events: List<ProgressEvent>, activities: List<ListActivityEntity>, media: Map<Int, Media>, zone: ZoneId): String {
        data class Row(val at: Long, val cells: List<Any?>)
        val fromApp = events.map { e ->
            val m = media[e.mediaId]
            Row(e.at, listOf(Csv.time(e.at, zone), e.mediaId, m?.titleRomaji, e.kind.name, "progress", "${e.from}", "${e.to}", "app"))
        }
        val fromAniList = activities.map { a ->
            Row(a.createdAt, listOf(Csv.time(a.createdAt, zone), a.mediaId, a.titleRomaji ?: media[a.mediaId]?.titleRomaji, a.kind.name, a.status, a.progress ?: "", "", "anilist"))
        }
        val header = listOf("date", "anilist_id", "title", "type", "event", "progress", "progress_to", "source")
        return Csv.table(header, (fromApp + fromAniList).sortedByDescending { it.at }.map { it.cells })
    }

    fun reviews(rows: List<ReviewWithMedia>, zone: ZoneId): String = Csv.table(
        listOf("date", "anilist_id", "title", "score_100", "summary", "review", "private", "likes", "votes", "url"),
        rows.map { r ->
            val v = r.review
            listOf(Csv.time(v.createdAt, zone), v.mediaId, r.media?.titleRomaji, v.score, v.summary, v.body, v.isPrivate, v.rating, v.ratingAmount, "https://anilist.co/review/${v.id}")
        },
    )

    fun favorites(anime: List<Media>, manga: List<Media>, characters: List<FavCharacter>): String = Csv.table(
        listOf("type", "anilist_id", "name", "url"),
        anime.map { listOf("anime", it.id, it.titleRomaji, url(MediaKind.ANIME, it.id)) } +
            manga.map { listOf("manga", it.id, it.titleRomaji, url(MediaKind.MANGA, it.id)) } +
            characters.map { listOf("character", it.id, it.name, "https://anilist.co/character/${it.id}") },
    )

    /** Postagens de texto e mensagens no perfil (as suas e as que deixaram para você). */
    fun posts(items: List<ActivityItem>, zone: ZoneId): String = Csv.table(
        listOf("date", "id", "type", "author", "recipient", "text", "likes", "replies", "private", "url"),
        items.sortedByDescending { it.createdAt }.map { a ->
            listOf(Csv.time(a.createdAt, zone), a.id, a.kind.name, a.user?.name, a.recipient?.name, a.text, a.likeCount, a.replyCount, a.isPrivate, "https://anilist.co/activity/${a.id}")
        },
    )

    fun profile(p: Profile?, exportedAt: Long, appVersion: String, zone: ZoneId): String = Csv.table(
        listOf("field", "value"),
        listOfNotNull(
            listOf("name", p?.name), listOf("anilist_id", p?.id), p?.let { listOf("url", "https://anilist.co/user/${it.name}") },
            listOf("exported_at", Csv.time(exportedAt, zone)), listOf("app_version", appVersion),
            listOf("anime_count", p?.animeCount), listOf("episodes_watched", p?.episodesWatched), listOf("minutes_watched", p?.minutesWatched),
            listOf("manga_count", p?.mangaCount), listOf("chapters_read", p?.chaptersRead), listOf("volumes_read", p?.volumesRead),
            listOf("anime_custom_lists", p?.animeCustomLists.orEmpty().joinToString("; ")),
            listOf("manga_custom_lists", p?.mangaCustomLists.orEmpty().joinToString("; ")),
        ),
    )

    /** Listas de curadoria: uma linha por obra, na ordem da lista (lista vazia sai com uma linha só). */
    fun curatedLists(c: dev.viko.listaanimes.domain.Curation): String = Csv.table(
        listOf("list", "description", "ranked", "position", "type", "anilist_id", "title", "note", "url"),
        c.lists.flatMap { l ->
            if (l.items.isEmpty()) listOf(listOf(l.title, l.description, l.ranked, null, null, null, null, null, null))
            else l.items.mapIndexed { i, it ->
                listOf(l.title, l.description, l.ranked, i + 1, it.kind.name.lowercase(), it.mediaId, it.titleRomaji ?: it.titleEnglish, it.note, url(it.kind, it.mediaId))
            }
        },
    )
}
