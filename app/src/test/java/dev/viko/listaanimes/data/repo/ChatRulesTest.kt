package dev.viko.listaanimes.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** Respostas como conversa: bolhas agrupadas por pessoa, separadores de dia e marcação com @. */
class ChatRulesTest {
    private val ana = UserRef(1, "Ana", null)
    private val bia = UserRef(2, "Bia", null)
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 15)
    private fun at(day: LocalDate, h: Int, m: Int) = day.atTime(h, m).toEpochSecond(zone)
    private fun r(id: Int, u: UserRef, t: Long) = ReplyItem(id, u, "x$id", t, 0, false)

    @Test fun groupsConsecutiveRepliesOfSamePerson() {
        val replies = listOf(
            r(1, ana, at(today, 10, 0)), r(2, ana, at(today, 10, 3)),
            r(3, bia, at(today, 10, 4)), r(4, ana, at(today, 10, 30)),
        )
        val bubbles = ChatRules.entries(replies, me = 2, today = today, zone = zone).filterIsInstance<ChatEntry.Bubble>()
        assertEquals(listOf(true, false, true, true), bubbles.map { it.firstOfRun })
        assertEquals(listOf(false, true, true, true), bubbles.map { it.lastOfRun })
        assertEquals(listOf(false, false, true, false), bubbles.map { it.mine })
    }

    /** Mesma pessoa depois de muito tempo começa um grupo novo (com nome e foto de novo). */
    @Test fun longGapStartsNewRun() {
        val replies = listOf(r(1, ana, at(today, 10, 0)), r(2, ana, at(today, 11, 0)))
        val bubbles = ChatRules.entries(replies, me = null, today = today, zone = zone).filterIsInstance<ChatEntry.Bubble>()
        assertEquals(listOf(true, true), bubbles.map { it.firstOfRun })
    }

    @Test fun daySeparators() {
        val replies = listOf(
            r(1, ana, at(today.minusDays(3), 9, 0)), r(2, bia, at(today.minusDays(1), 9, 0)),
            r(3, ana, at(today, 9, 0)), r(4, bia, at(today, 9, 1)),
        )
        val days = ChatRules.entries(replies, me = null, today = today, zone = zone).filterIsInstance<ChatEntry.Day>()
        assertEquals(listOf(DayLabel.DATE, DayLabel.YESTERDAY, DayLabel.TODAY), days.map { it.label })
        assertEquals(today.minusDays(3), days.first().date)
    }

    @Test fun mentionQueryAtCursor() {
        assertEquals("an", ChatRules.mentionQuery("oi @an", 6))
        assertEquals("", ChatRules.mentionQuery("oi @", 4))
        assertNull(ChatRules.mentionQuery("oi @ana tudo", 12))   // já passou do nome
        assertNull(ChatRules.mentionQuery("email@ana", 9))        // @ no meio de palavra não conta
        assertEquals("an", ChatRules.mentionQuery("@an", 3))
    }

    @Test fun applyMentionReplacesPartialName() {
        val (text, cursor) = ChatRules.applyMention("oi @an, tudo?", 6, "Ana")
        assertEquals("oi @Ana , tudo?", text)
        assertEquals(8, cursor)
    }

    @Test fun suggestionsPreferPeopleInTheConversation() {
        val people = listOf(UserRef(3, "Anabela", null), ana, bia, UserRef(4, "andre", null))
        val inThread = setOf(1)
        assertEquals(listOf("Ana", "Anabela", "andre"), ChatRules.suggest("an", people, inThread, me = 2).map { it.name })
        assertEquals(listOf("Ana", "Anabela", "andre"), ChatRules.suggest("", people, inThread, me = 2).map { it.name })
    }
}
