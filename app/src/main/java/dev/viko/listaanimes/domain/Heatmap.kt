package dev.viko.listaanimes.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Mapa de calor do perfil, no jeito dos commits do GitHub: uma coluna por semana (domingo a sábado),
 * do mais antigo à esquerda até a semana de hoje à direita.
 */
object Heatmap {
    const val WEEKS = 53

    /** Episódios vistos por dia (só anime; reassistir conta). */
    fun episodesPerDay(units: List<ConsumedUnits>, zone: ZoneId): Map<LocalDate, Int> =
        units.filter { it.kind == MediaKind.ANIME }
            .groupBy { Instant.ofEpochSecond(it.at).atZone(zone).toLocalDate() }
            .mapValues { (_, u) -> u.sumOf { it.count } }

    /** Colunas de 7 dias terminando na semana de [today]; dias depois de hoje ficam null. */
    fun weeks(today: LocalDate, weeks: Int = WEEKS): List<List<LocalDate?>> {
        val lastSunday = today.minusDays((today.dayOfWeek.value % 7).toLong())
        val first = lastSunday.minusWeeks((weeks - 1).toLong())
        return List(weeks) { w -> List(7) { d -> first.plusDays(w * 7L + d).takeIf { !it.isAfter(today) } } }
    }

    /** 0 = nada; 1..4 por quartos do maior dia (um dia isolado alto não apaga o resto). */
    fun level(count: Int, max: Int): Int = when {
        count <= 0 || max <= 0 -> 0
        else -> (1 + (count - 1) * 4 / max).coerceIn(1, 4)
    }

    fun firstDayShown(today: LocalDate, weeks: Int = WEEKS): LocalDate = weeks(today, weeks).first().first()!!

}
