package dev.viko.listaanimes.domain

import dev.viko.listaanimes.i18n.t

enum class SearchSort(val key: String?) {
    RELEVANCE(null), POPULARITY("POPULARITY_DESC"), SCORE("SCORE_DESC"), NEWEST("START_DATE_DESC"), TRENDING("TRENDING_DESC");

    val label: String get() = when (this) {
        RELEVANCE -> t("Relevância")
        POPULARITY -> t("Popularidade")
        SCORE -> t("Nota")
        NEWEST -> t("Mais recentes")
        TRENDING -> t("Em alta")
    }
}

/** Filtros da busca de anime e mangá. */
@kotlinx.serialization.Serializable
data class SearchFilters(
    val sort: SearchSort = SearchSort.RELEVANCE,
    val formats: Set<String> = emptySet(),
    val genres: Set<String> = emptySet(),
    val tags: Set<String> = emptySet(),
    val hideOnList: Boolean = false,
    val excludedGenres: Set<String> = emptySet(),
    val excludedTags: Set<String> = emptySet(),
) {
    val activeCount: Int get() = listOf(sort != SearchSort.RELEVANCE, formats.isNotEmpty(), genres.isNotEmpty(), tags.isNotEmpty(), hideOnList, excludedGenres.isNotEmpty(), excludedTags.isNotEmpty()).count { it }

    /** Relevância só existe com texto; sem texto, cai para popularidade. */
    fun sortKeys(hasText: Boolean): List<String> = sort.key?.let { listOf(it) }
        ?: if (hasText) listOf("SEARCH_MATCH", "POPULARITY_DESC") else listOf("POPULARITY_DESC")

    /** Com algum filtro, dá para buscar sem digitar nada; só texto pede duas letras. */
    fun canSearch(text: String): Boolean = text.trim().length >= 2 || activeCount > 0
}
