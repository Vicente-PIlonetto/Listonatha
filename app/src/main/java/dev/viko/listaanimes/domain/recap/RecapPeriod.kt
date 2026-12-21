package dev.viko.listaanimes.domain.recap

import java.time.LocalDate

/** Que ano a Retrospectiva mostra e até quando os dados valem. */
object RecapPeriod {
    /** Em dezembro, o ano corrente; de janeiro a novembro, o ano anterior (já fechado). */
    fun defaultYear(today: LocalDate): Int = if (today.monthValue == 12) today.year else today.year - 1

    /** O atalho só aparece na temporada: de 1º de dezembro até 10 de janeiro; depois some até o próximo dezembro. */
    fun inSeason(today: LocalDate): Boolean = today.monthValue == 12 || (today.monthValue == 1 && today.dayOfMonth <= 10)

    /** O ano ainda não acabou: dá para atualizar e o texto diz até quando os dados vão. */
    fun isOpen(year: Int, today: LocalDate): Boolean = today.year <= year

    /** "Dados até": o dia da última atualização, nunca depois de 31/12 do ano. */
    fun dataUntil(year: Int, updated: LocalDate): LocalDate = minOf(updated, LocalDate.of(year, 12, 31))
}
