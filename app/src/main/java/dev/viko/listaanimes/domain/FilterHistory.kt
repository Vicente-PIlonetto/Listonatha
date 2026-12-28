package dev.viko.listaanimes.domain

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Filtros usados recentemente na busca (por conta), para reaplicar com um toque. */
object FilterHistory {
    const val MAX = 8
    private val json = Json { ignoreUnknownKeys = true }

    /** Põe [f] no topo; filtros vazios não entram e repetidos sobem em vez de duplicar. */
    fun push(list: List<SearchFilters>, f: SearchFilters): List<SearchFilters> =
        if (f.activeCount == 0) list else (listOf(f) + list.filter { it != f }).take(MAX)

    /** "Action + Romance · TV · Popularidade". */
    fun label(f: SearchFilters, sortLabel: (SearchSort) -> String = { it.label }, hiddenLabel: String? = null, excludedLabel: (String) -> String = { "-$it" }): String = listOfNotNull(
        (f.genres.sorted() + f.tags.sorted()).takeIf { it.isNotEmpty() }?.joinToString(" + "),
        (f.excludedGenres.sorted() + f.excludedTags.sorted()).takeIf { it.isNotEmpty() }?.joinToString(", ")?.let(excludedLabel),
        f.formats.sorted().takeIf { it.isNotEmpty() }?.joinToString(", "),
        f.sort.takeIf { it != SearchSort.RELEVANCE }?.let(sortLabel),
        hiddenLabel?.takeIf { f.hideOnList },
    ).joinToString(" · ")

    fun encode(list: List<SearchFilters>): String = json.encodeToString(ListSerializer(SearchFilters.serializer()), list)
    fun decode(text: String?): List<SearchFilters> =
        text?.let { runCatching { json.decodeFromString(ListSerializer(SearchFilters.serializer()), it) }.getOrNull() }.orEmpty()
}
