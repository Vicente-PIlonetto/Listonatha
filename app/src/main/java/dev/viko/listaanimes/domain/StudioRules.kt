package dev.viko.listaanimes.domain

enum class ListFilter { ALL, ON_LIST, OFF_LIST }

/** Filtros e agrupamento da página do estúdio. */
object StudioRules {
    fun filterByList(items: List<Media>, onList: Set<Int>, f: ListFilter): List<Media> = when (f) {
        ListFilter.ALL -> items
        ListFilter.ON_LIST -> items.filter { it.id in onList }
        ListFilter.OFF_LIST -> items.filter { it.id !in onList }
    }

    /** Com filtro, a primeira página pode mostrar pouco: segue carregando até ter [MIN_SHOWN] linhas ou acabar. */
    const val MIN_SHOWN = 15
    fun needsMore(shown: Int, hasNext: Boolean): Boolean = hasNext && shown < MIN_SHOWN

    /** Sem ano (ainda sem data) primeiro, depois do ano mais novo para o mais antigo. */
    fun groupByYear(items: List<Media>): List<Pair<Int?, List<Media>>> =
        items.groupBy { it.startYear ?: it.seasonYear }
            .toList()
            .sortedWith(compareBy<Pair<Int?, List<Media>>> { it.first != null }.thenByDescending { it.first })
}
