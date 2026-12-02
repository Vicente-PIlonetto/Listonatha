package dev.viko.listaanimes.domain

/** "Parados": vendo/lendo sem mexer há [DAYS]+ dias. Em lançamento e em dia não conta (está só esperando episódio). */
object Stalled {
    const val DAYS = 30L

    fun find(rows: List<Pair<ListEntry, Media>>, nowSec: Long): List<Pair<ListEntry, Media>> =
        rows.filter { (e, m) ->
            e.status == ListStatus.CURRENT && e.updatedAt > 0 && nowSec - e.updatedAt >= DAYS * 86400 &&
                !(m.status == "RELEASING" && ProgressRules.episodesBehind(e, m, nowSec) == 0)
        }.sortedBy { it.first.updatedAt }
}
