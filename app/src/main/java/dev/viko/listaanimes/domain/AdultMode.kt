package dev.viko.listaanimes.domain

/**
 * Onde as obras adultas aparecem (#152).
 * - 18+ desligado: em lugar nenhum.
 * - 18+ ligado, aba Hentai desligada: misturadas no resto do app, como antes.
 * - 18+ ligado e aba Hentai ligada: só na aba Hentai; Início, Descobrir, buscas e recomendações ficam sem elas.
 * Desligar a aba não apaga nada da lista: as obras só voltam a aparecer misturadas (ou somem, sem o 18+).
 */
object AdultMode {
    fun tabOn(showAdult: Boolean, hentaiTab: Boolean) = showAdult && hentaiTab

    /** Filtro de 18+ nas buscas comuns: null = sem filtro (mostra tudo), false = só não adultas. */
    fun regularFilter(showAdult: Boolean, hentaiTab: Boolean): Boolean? = if (showAdult && !hentaiTab) null else false

    fun inRegular(m: Media, showAdult: Boolean, hentaiTab: Boolean) = !m.isAdult || (showAdult && !hentaiTab)

    fun inHentaiTab(m: Media, showAdult: Boolean, hentaiTab: Boolean) = m.isAdult && tabOn(showAdult, hentaiTab)
}
