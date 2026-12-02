package dev.viko.listaanimes.domain

/** O que aparece no widget "Assistindo": vendo ou revendo, mexidos por último primeiro. */
object WidgetPick {
    const val MAX = 4

    fun watching(entries: List<ListEntry>): List<ListEntry> =
        entries.filter { it.status == ListStatus.CURRENT || it.status == ListStatus.REPEATING }
            .sortedByDescending { it.updatedAt }
            .take(MAX)
}
