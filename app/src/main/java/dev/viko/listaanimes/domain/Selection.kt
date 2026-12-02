package dev.viko.listaanimes.domain

/** Seleção de várias obras na lista. */
object Selection {
    fun toggle(sel: Set<Int>, id: Int): Set<Int> = if (id in sel) sel - id else sel + id

    /** Tocar no cabeçalho de um status: marca o grupo todo, ou desmarca se já estava todo marcado. */
    fun toggleAll(sel: Set<Int>, group: List<Int>): Set<Int> = if (sel.containsAll(group)) sel - group.toSet() else sel + group
}
