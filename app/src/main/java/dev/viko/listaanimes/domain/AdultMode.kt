package dev.viko.listaanimes.domain

/**
 * Onde as obras adultas aparecem (#152).
 * - 18+ desligado: em lugar nenhum.
 * - 18+ ligado, aba Hentai desligada: misturadas no resto do app, como antes.
 * - 18+ ligado e aba Hentai ligada: só na aba Hentai; Início, Descobrir, buscas e recomendações ficam sem elas.
 * Desligar a aba não apaga nada da lista: as obras só voltam a aparecer misturadas (ou somem, sem o 18+).
 */
object AdultMode {
    /** Aba Hentai das Estatísticas. LOCKED: a pessoa vê a aba, mas pediu para não ver 18+ de outras contas. */
    enum class StatsTab { HIDDEN, LOCKED, SHOWN }

    fun statsTab(showAdult: Boolean, mine: Boolean, othersAdult: Boolean): StatsTab = when {
        !showAdult -> StatsTab.HIDDEN
        mine || othersAdult -> StatsTab.SHOWN
        else -> StatsTab.LOCKED
    }

    fun tabOn(showAdult: Boolean, hentaiTab: Boolean) = showAdult && hentaiTab

    /** Filtro de 18+ nas buscas comuns: null = sem filtro (mostra tudo), false = só não adultas. */
    fun regularFilter(showAdult: Boolean, hentaiTab: Boolean): Boolean? = if (showAdult && !hentaiTab) null else false

    fun inRegular(m: Media, showAdult: Boolean, hentaiTab: Boolean) = !m.isAdult || (showAdult && !hentaiTab)

    fun inHentaiTab(m: Media, showAdult: Boolean, hentaiTab: Boolean) = m.isAdult && tabOn(showAdult, hentaiTab)
}
