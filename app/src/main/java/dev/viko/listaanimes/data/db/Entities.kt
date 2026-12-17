package dev.viko.listaanimes.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.Media
import kotlinx.serialization.Serializable

/** Nota especial guardada só no app, com a posição exata (1 = S ... 12 = SSS+++). */
@Serializable
@Entity(tableName = "special_score")
data class SpecialScore(@PrimaryKey val mediaId: Int, val position: Int)

/** Mudança feita no app que ainda não foi enviada ao AniList. Enviadas em ordem de [seq]. */
@Serializable
@Entity(tableName = "pending_change")
data class PendingChange(
    @PrimaryKey(autoGenerate = true) val seq: Long = 0,
    val mediaId: Int,
    val type: ChangeType,
    /** JSON de EntryPatch para SAVE; id da entrada para DELETE. */
    val payload: String,
    val createdAt: Long,
    val attempts: Int = 0,
)

enum class ChangeType { SAVE, DELETE }

@Serializable
@Entity(tableName = "review_draft")
data class ReviewDraft(
    @PrimaryKey val mediaId: Int,
    val reviewId: Int? = null,
    val summary: String = "",
    val body: String = "",
    val score: Int = 0,
    val isPrivate: Boolean = false,
    val updatedAt: Long = 0,
)

@Entity(tableName = "review")
data class ReviewEntity(
    @PrimaryKey val id: Int,
    val mediaId: Int,
    val userId: Int,
    val userName: String?,
    val userAvatar: String?,
    val summary: String,
    val body: String,
    val score: Int,
    val isPrivate: Boolean,
    val rating: Int,
    val ratingAmount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val mine: Boolean,
)

@Entity(tableName = "airing")
data class AiringEntity(
    @PrimaryKey val id: Int,
    val mediaId: Int,
    val episode: Int,
    val airingAt: Long,
)

/** Cache genérico de respostas (detalhe, Descobrir, perfil, notificações...). */
@Entity(tableName = "cache_blob")
data class CacheBlob(@PrimaryKey val key: String, val json: String, val fetchedAt: Long)

@Entity(tableName = "notified_episode")
data class NotifiedEpisode(@PrimaryKey val key: String, val at: Long)

data class EntryWithMedia(
    @Embedded val entry: ListEntry,
    @Relation(parentColumn = "mediaId", entityColumn = "id") val media: Media?,
    @Relation(parentColumn = "mediaId", entityColumn = "mediaId") val special: SpecialScore?,
)

data class AiringWithMedia(
    @Embedded val airing: AiringEntity,
    @Relation(parentColumn = "mediaId", entityColumn = "id") val media: Media?,
)

data class ReviewWithMedia(
    @Embedded val review: ReviewEntity,
    @Relation(parentColumn = "mediaId", entityColumn = "id") val media: Media?,
)

/**
 * Dados que só existem no aparelho de uma conta que não está ativa (notas especiais, rascunhos,
 * fila de envio, estilo do perfil, filtros recentes). Voltam para as tabelas normais quando a conta entra de novo.
 */
@Entity(tableName = "account_stash", primaryKeys = ["accountId", "kind"])
data class AccountStash(val accountId: Int, val kind: String, val json: String)

/** Mudança de progresso feita no app: base do histórico de episódios e capítulos. */
@Entity(tableName = "progress_event", indices = [androidx.room.Index(value = ["accountId", "mediaId"])])
data class ProgressEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Int,
    val mediaId: Int,
    val kind: dev.viko.listaanimes.domain.MediaKind,
    val from: Int,
    val to: Int,
    val at: Long,
)

/**
 * Atividade de lista do AniList guardada no aparelho, por conta (Annual Recap #48, histórico #52).
 * Título e capa ficam junto para obras que já saíram da lista continuarem aparecendo.
 */
@Entity(tableName = "list_activity", indices = [androidx.room.Index(value = ["accountId", "createdAt"])])
data class ListActivityEntity(
    @PrimaryKey val id: Long,
    val accountId: Int,
    val mediaId: Int,
    val kind: dev.viko.listaanimes.domain.MediaKind,
    val status: String,
    val progress: String?,
    val createdAt: Long,
    val total: Int?,
    val duration: Int?,
    val titleRomaji: String?,
    val titleEnglish: String?,
    val cover: String?,
)

/** Até onde o histórico de atividades de uma conta já foi baixado. */
@Entity(tableName = "activity_sync")
data class ActivitySyncState(
    @PrimaryKey val accountId: Int,
    /** createdAt da atividade mais antiga já baixada. */
    val oldestAt: Long?,
    /** createdAt da mais recente (as novas são buscadas a partir daqui, com folga). */
    val newestAt: Long?,
    /** O AniList não tem nada mais antigo que [oldestAt]. */
    val reachedEnd: Boolean,
    val updatedAt: Long,
)
