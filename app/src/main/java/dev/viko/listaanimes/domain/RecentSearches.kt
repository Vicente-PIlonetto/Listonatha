package dev.viko.listaanimes.domain

/** Histórico da barra de busca: mais recente primeiro, sem repetir (ignorando maiúsculas), até [MAX]. */
object RecentSearches {
    const val MAX = 8

    fun push(list: List<String>, q: String): List<String> {
        val text = q.trim()
        if (text.length < 2) return list
        return (listOf(text) + list.filterNot { it.equals(text, ignoreCase = true) }).take(MAX)
    }
}
