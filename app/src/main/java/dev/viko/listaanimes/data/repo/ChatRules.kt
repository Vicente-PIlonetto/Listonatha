package dev.viko.listaanimes.data.repo

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class DayLabel { TODAY, YESTERDAY, DATE }

sealed interface ChatEntry {
    data class Day(val date: LocalDate, val label: DayLabel) : ChatEntry
    /** [firstOfRun]: mostra nome e foto; [lastOfRun]: fecha o grupo (espaço maior depois). */
    data class Bubble(val reply: ReplyItem, val mine: Boolean, val firstOfRun: Boolean, val lastOfRun: Boolean) : ChatEntry
}

/** Respostas de uma atividade mostradas como conversa, e a marcação de pessoas com @. */
object ChatRules {
    /** Respostas seguidas da mesma pessoa com até 10 min entre elas ficam no mesmo grupo. */
    private const val RUN_GAP_SEC = 10 * 60

    fun entries(replies: List<ReplyItem>, me: Int?, today: LocalDate, zone: ZoneId): List<ChatEntry> {
        val sorted = replies.sortedBy { it.createdAt }
        fun day(r: ReplyItem) = Instant.ofEpochSecond(r.createdAt).atZone(zone).toLocalDate()
        fun sameRun(a: ReplyItem, b: ReplyItem) =
            a.user?.id != null && a.user.id == b.user?.id && b.createdAt - a.createdAt <= RUN_GAP_SEC && day(a) == day(b)
        val out = mutableListOf<ChatEntry>()
        sorted.forEachIndexed { i, r ->
            val prev = sorted.getOrNull(i - 1)
            val next = sorted.getOrNull(i + 1)
            val d = day(r)
            if (prev == null || day(prev) != d) {
                val label = when (d) { today -> DayLabel.TODAY; today.minusDays(1) -> DayLabel.YESTERDAY; else -> DayLabel.DATE }
                out += ChatEntry.Day(d, label)
            }
            out += ChatEntry.Bubble(
                r, mine = me != null && r.user?.id == me,
                firstOfRun = prev == null || !sameRun(prev, r), lastOfRun = next == null || !sameRun(r, next),
            )
        }
        return out
    }

    /** O nome parcial depois de um @ que está sendo digitado no cursor, ou null se não há marcação em curso. */
    fun mentionQuery(text: String, cursor: Int): String? {
        if (cursor < 1 || cursor > text.length) return null
        val at = text.lastIndexOf('@', cursor - 1)
        if (at < 0) return null
        if (at > 0 && !text[at - 1].isWhitespace()) return null
        val part = text.substring(at + 1, cursor)
        return part.takeIf { it.all { c -> c.isLetterOrDigit() || c == '_' } }
    }

    /** Troca o @parcial no cursor por @Nome e um espaço; devolve o texto e a nova posição do cursor. */
    fun applyMention(text: String, cursor: Int, name: String): Pair<String, Int> {
        val q = mentionQuery(text, cursor) ?: return text to cursor
        val start = cursor - q.length - 1
        val insert = "@$name "
        return (text.substring(0, start) + insert + text.substring(cursor)) to (start + insert.length)
    }

    /** Sugestões para o @: quem está na conversa primeiro, depois os outros; nunca a própria pessoa. */
    fun suggest(query: String, people: List<UserRef>, inThread: Set<Int>, me: Int?, max: Int = 6): List<UserRef> =
        people.distinctBy { it.id }
            .filter { it.id != me && it.name.startsWith(query, ignoreCase = true) }
            .sortedWith(compareBy<UserRef> { it.id !in inThread }.thenBy { it.name.lowercase() })
            .take(max)
}
