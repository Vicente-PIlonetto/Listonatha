package dev.viko.listaanimes.domain

/** O que aparece no widget "Assistindo": vendo ou revendo, mexidos por último primeiro. */
object WidgetPick {
    /** Mesmo teto do arranjo do widget (o arranjo decide quantas cabem). */
    const val MAX = WidgetLayout.MAX

    fun watching(entries: List<ListEntry>): List<ListEntry> =
        entries.filter { it.status == ListStatus.CURRENT || it.status == ListStatus.REPEATING }
            .sortedByDescending { it.updatedAt }
            .take(MAX)
}
