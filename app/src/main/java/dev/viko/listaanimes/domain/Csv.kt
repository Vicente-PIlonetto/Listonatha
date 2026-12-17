package dev.viko.listaanimes.domain

/**
 * CSV no formato que planilhas abrem direto (RFC 4180): vírgula, CRLF, aspas dobradas.
 * Começa com BOM para o Excel ler acentos e japonês como UTF-8.
 */
object Csv {
    const val BOM = "\uFEFF"

    fun cell(value: Any?): String {
        val s = when (value) {
            null -> ""
            is Boolean -> if (value) "true" else "false"
            else -> value.toString()
        }
        val quote = s.any { it == ',' || it == '"' || it == '\n' || it == '\r' } || s != s.trim()
        return if (quote) "\"" + s.replace("\"", "\"\"") + "\"" else s
    }

    fun line(cells: List<Any?>): String = cells.joinToString(",") { cell(it) } + "\r\n"

    fun table(header: List<String>, rows: List<List<Any?>>): String =
        BOM + line(header) + rows.joinToString("") { line(it) }

    /** Data parcial do AniList como ISO: 2024-05-03, 2024-05 ou 2024; vazia quando não tem ano. */
    fun date(d: FuzzyDate): String = when {
        d.year == null -> ""
        d.month == null -> "%04d".format(d.year)
        d.day == null -> "%04d-%02d".format(d.year, d.month)
        else -> "%04d-%02d-%02d".format(d.year, d.month, d.day)
    }

    /** Segundos desde 1970 como data e hora local, sem fuso (2024-05-03 21:07). */
    fun time(epochSec: Long, zone: java.time.ZoneId): String =
        if (epochSec <= 0) "" else java.time.Instant.ofEpochSecond(epochSec).atZone(zone).toLocalDateTime()
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
}
