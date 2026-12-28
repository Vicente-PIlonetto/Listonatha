package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.domain.FuzzyDate
import dev.viko.listaanimes.domain.Media
import kotlinx.serialization.Serializable

@Serializable data class StaffCredit(val name: String, val role: String, val id: Int = 0, val image: String? = null)
@Serializable data class StudioRef(val id: Int, val name: String)
@Serializable data class TagRef(val name: String, val rank: Int, val spoiler: Boolean)
@Serializable data class StreamLink(val site: String, val url: String, val language: String?, val color: String?, val icon: String? = null, val notes: String? = null)

/** Um serviço na página da obra, com um ou mais links (dublado e legendado, por exemplo). */
data class StreamGroup(val site: String, val options: List<StreamLink>)

fun streamGroups(links: List<StreamLink>): List<StreamGroup> = links.groupBy { it.site }.map { (site, l) -> StreamGroup(site, l.distinctBy { it.url }) }

/** Nome de cada opção: idioma e observação do AniList. Nomes iguais (ou sem nenhum) ganham número. */
fun streamLabels(options: List<StreamLink>, language: (String) -> String): List<String> {
    val names = options.map { o ->
        val note = o.notes?.trim()?.takeIf { it.isNotEmpty() }?.let { when (it.lowercase()) { "dub" -> dev.viko.listaanimes.i18n.t("Dublado"); "sub" -> dev.viko.listaanimes.i18n.t("Legendado"); else -> it } }
        listOfNotNull(o.language?.let(language), note).joinToString(" · ")
    }
    return names.mapIndexed { i, n ->
        when {
            n.isEmpty() -> dev.viko.listaanimes.i18n.t("Link {0}", i + 1)
            names.count { it == n } > 1 -> "$n ${names.take(i + 1).count { it == n }}"
            else -> n
        }
    }
}
@Serializable data class RelationRef(val type: String, val media: Media)
@Serializable data class CharacterRef(val name: String, val image: String?, val role: String?, val id: Int = 0)

/** Página de personagem (ficha do AniList). */
data class CharacterInfo(
    val id: Int,
    val name: String,
    val native: String?,
    val alternative: List<String>,
    val image: String?,
    val description: String,
    val gender: String?,
    val age: String?,
    val birthday: String?,
    val bloodType: String?,
    val favourites: Int,
    val siteUrl: String?,
    val appearances: List<CharacterAppearance>,
    val isFavourite: Boolean = false,
)

data class CharacterAppearance(
    val media: Media, val role: String?, val voiceActor: String?, val voiceActorImage: String?, val voiceActorId: Int = 0,
    /** Dubladores em todos os idiomas (o AniList manda o idioma em inglês: "Japanese", "Portuguese"...). */
    val voices: List<VoiceCredit> = emptyList(),
)

data class VoiceCredit(val id: Int, val name: String, val image: String?, val language: String)

/** Página de staff (#64): autores, diretores, dubladores... */
data class StaffInfo(
    val id: Int,
    val name: String,
    val native: String?,
    val alternative: List<String>,
    val image: String?,
    val description: String,
    val occupations: List<String>,
    val gender: String?,
    val age: Int?,
    val birthday: String?,
    val death: String?,
    val yearsActive: String?,
    val homeTown: String?,
    val favourites: Int,
    val siteUrl: String?,
)

/** Uma página de créditos de produção: a obra e a função. */
data class StaffWorksPage(val items: List<Pair<Media, String?>>, val hasNext: Boolean)

/** Uma página de papéis de voz: a obra e os personagens dublados nela. */
data class StaffVoicesPage(val items: List<Pair<Media, List<CharacterRef>>>, val hasNext: Boolean)

/** Elenco completo de uma obra (#148): personagem e quem dubla no idioma escolhido (pode não ter). */
data class CastRow(val character: CharacterRef, val voice: PersonHit?)
data class CrewPage(val items: List<StaffCredit>, val hasNext: Boolean)
data class CastPage(val items: List<CastRow>, val hasNext: Boolean)

@Serializable
data class MediaDetail(
    val media: Media,
    val description: String = "",
    val meanScore: Int? = null,
    val source: String? = null,
    val siteUrl: String? = null,
    val endDate: FuzzyDate? = null,
    val studios: List<String> = emptyList(),
    val studioRefs: List<StudioRef> = emptyList(),
    val staff: List<StaffCredit> = emptyList(),
    val tags: List<TagRef> = emptyList(),
    val links: List<StreamLink> = emptyList(),
    val relations: List<RelationRef> = emptyList(),
    val characters: List<CharacterRef> = emptyList(),
    val recommendations: List<Media> = emptyList(),
)

@Serializable
data class Profile(
    val id: Int,
    val name: String,
    val avatar: String?,
    val banner: String?,
    val animeCount: Int,
    val animeMean: Double,
    val minutesWatched: Int,
    val episodesWatched: Int,
    val mangaCount: Int,
    val mangaMean: Double,
    val chaptersRead: Int,
    val volumesRead: Int,
    val about: String = "",
    val favCharacters: List<FavCharacter> = emptyList(),
    /** Nomes das listas personalizadas da conta. */
    val animeCustomLists: List<String> = emptyList(),
    val mangaCustomLists: List<String> = emptyList(),
)

/** Personagem favorito (perfil). */
@Serializable data class FavCharacter(val id: Int, val name: String, val image: String?)

@Serializable
data class AppNotification(
    val id: Int,
    /** AIRING, RELATED, DATA_CHANGE ou SOCIAL. */
    val kind: String,
    val text: String,
    val createdAt: Long,
    val media: Media? = null,
    val user: UserRef? = null,
    val activityId: Int? = null,
    val threadId: Int? = null,
    /** Tipo do AniList (ex.: ActivityLikeNotification); null nas guardadas por versões antigas. */
    val type: String? = null,
)

@Serializable
data class DiscoverSection(val key: String, val title: String, val items: List<Media>)

@Serializable
data class TagInfo(val name: String, val category: String?, val isAdult: Boolean = false)

@Serializable
data class GenresTags(val genres: List<String>, val tags: List<TagInfo>)

@Serializable
data class RecommendationGroup(val because: Media, val scoreRaw: Int, val special: Int?, val items: List<Media>)

enum class SearchKind { ANIME, MANGA, CHARACTER, STAFF, STUDIO }

/** Resultado de busca de personagem, staff ou estúdio. */
data class PersonHit(val id: Int, val name: String, val image: String?, val subtitle: String?, val url: String?)

/** Uma página de obras de um estúdio. */
data class StudioPage(val id: Int, val name: String, val favourites: Int, val items: List<Media>, val hasNext: Boolean)
