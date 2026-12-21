package dev.viko.listaanimes.domain

/**
 * Ordem da franquia: as obras ligadas por prequel/sequel (linha principal) e as histórias paralelas
 * (filmes, OVAs, especiais), do mesmo tipo da obra aberta, na ordem de lançamento.
 */
object Franchise {
    data class Item(val media: Media, val main: Boolean)

    /** Relações seguidas na busca; resumos, spin-offs e versões alternativas ficam de fora. */
    val FOLLOW = setOf("PREQUEL", "SEQUEL", "SIDE_STORY", "PARENT")
    private val LINE = setOf("PREQUEL", "SEQUEL")

    /** [edges]: id da obra → relações dela (tipo, obra). */
    fun build(start: Media, edges: Map<Int, List<Pair<String, Media>>>): List<Item> {
        val all = mutableMapOf(start.id to start)
        edges.values.flatten().forEach { (_, m) -> if (m.kind == start.kind) all.putIfAbsent(m.id, m) }
        // Aberta numa história paralela: a linha principal é a da obra-mãe.
        val root = edges[start.id].orEmpty().firstOrNull { it.first == "PARENT" && it.second.kind == start.kind }?.second?.id ?: start.id
        val main = mutableSetOf(root)
        val queue = ArrayDeque(listOf(root))
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            edges[id].orEmpty().filter { it.first in LINE && it.second.kind == start.kind }.forEach { (_, m) -> if (main.add(m.id)) queue.add(m.id) }
        }
        return all.values.sortedWith(compareBy({ dateKey(it) == null }, { dateKey(it) ?: 0 }, { it.id }))
            .map { Item(it, it.id in main) }
    }

    private fun dateKey(m: Media): Int? = m.startDate?.takeIf { it > 0 } ?: m.startYear?.let { it * 10000 }
}
