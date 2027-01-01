package dev.viko.listaanimes.data.repo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationRulesTest {
    private val me = UserRef(1, "Eu", null)
    private val ana = UserRef(2, "Ana", null)
    private val leo = UserRef(3, "Leo", null)
    private fun msg(id: Int, from: UserRef, to: UserRef, at: Long, private: Boolean = true) =
        ActivityItem(id, ActivityKind.MESSAGE, from, recipient = to, text = "m$id", createdAt = at, replyCount = 0, likeCount = 0, isLiked = false, isPrivate = private)
    private fun reply(id: Int, from: UserRef, at: Long) = ReplyItem(id, from, "r$id", at, 0, false)

    @Test fun onePersonPerRowNewestFirst() {
        val list = ConversationRules.inbox(listOf(msg(1, ana, me, 10), msg(2, me, ana, 30), msg(3, leo, me, 20)), emptyList(), me.id)
        assertEquals(listOf("Ana", "Leo"), list.map { it.person.name })
        assertEquals("m2", list[0].text)
        assertTrue(list[0].mine)
        assertFalse(list[1].mine)
    }

    @Test fun messagesToMyselfAreNotAConversation() {
        assertEquals(emptyList<Conversation>(), ConversationRules.inbox(listOf(msg(1, me, me, 10)), emptyList(), me.id))
    }

    /** Quem responde pelo site escreve embaixo da mensagem: entra na conversa, na hora certa. */
    @Test fun repliesJoinTheConversationInOrder() {
        val lines = ConversationRules.lines(
            listOf(ChatMessage(msg(5, me, ana, 50), emptyList()), ChatMessage(msg(1, ana, me, 10, private = false), listOf(reply(1, me, 20), reply(9, leo, 30)))), me.id, ana.id,
        )
        assertEquals(listOf("m1", "r1", "m5"), lines.map { it.text })
        assertEquals(listOf(true, false, true), lines.map { it.ofMessage })
        assertEquals(listOf(true, true, false), lines.map { it.isPublic })
    }

    /** A página nova manda no trecho dela (o que foi apagado some); as mais velhas já abertas ficam. */
    @Test fun refreshingKeepsOlderPages() {
        val old = listOf(9, 8, 7, 3, 2).map { ChatMessage(msg(it, me, ana, it.toLong()), emptyList()) }
        val fresh = listOf(10, 9, 7).map { ChatMessage(msg(it, me, ana, it.toLong()), emptyList()) }
        assertEquals(listOf(10, 9, 7, 3, 2), ConversationRules.merge(old, fresh).map { it.item.id })
        assertEquals(emptyList<ChatMessage>(), ConversationRules.merge(old, emptyList()))
    }

    /** Os dois lados vêm em páginas separadas: a de um não pode apagar as antigas do outro. */
    @Test fun eachSideKeepsItsOwnOlderPages() {
        fun m(id: Int, from: UserRef) = ChatMessage(msg(id, from, if (from == me) ana else me, id.toLong()), emptyList())
        val merged = ConversationRules.merge(listOf(m(9, me), m(8, ana), m(5, ana), m(4, me)), listOf(m(10, me), m(9, me), m(3, ana)))
        assertEquals(listOf(10, 9, 4, 3), merged.map { it.item.id })
    }

    /** O AniList não lista o que mandei: a conversa que comecei vem do que o app guardou. */
    @Test fun conversationsIStartedStayInTheList() {
        val saved = ConversationRules.remember(emptyList(), leo, listOf(ReplyItem(4, me, "oi", 40, 0, false, ofMessage = true)), me.id)
        val list = ConversationRules.inbox(listOf(msg(1, ana, me, 10)), saved, me.id)
        assertEquals(listOf("Leo" to true, "Ana" to false), list.map { it.person.name to it.mine })
        assertEquals("nova", ConversationRules.inbox(listOf(msg(9, leo, me, 90).copy(text = "nova")), saved, me.id).single().text)
        assertEquals(emptyList<Conversation>(), ConversationRules.remember(saved, leo, emptyList(), me.id))
    }

    @Test fun aniListNeedsTwoCharacters() {
        assertFalse(ConversationRules.canSend(" k "))
        assertTrue(ConversationRules.canSend("oi"))
        assertFalse(ConversationRules.canSend("a".repeat(10_001)))
    }

    @Test fun previewShowsTheNameOfTheTitle() {
        val text = "esse é bom\nhttps://anilist.co/anime/154587/Sousou-no-Frieren"
        assertEquals(listOf(154587), ConversationRules.titleIds(text))
        assertEquals("esse é bom Frieren", ConversationRules.preview(text, mapOf(154587 to "Frieren"), "Obra", "Imagem"))
        assertEquals("esse é bom Obra", ConversationRules.preview(text, emptyMap(), "Obra", "Imagem"))
        assertEquals("Imagem", ConversationRules.preview("img100%(https://x.y/a.png)", emptyMap(), "Obra", "Imagem"))
    }

    @Test fun privateMessagesStayOutOfTheFeeds() {
        val a = UserRef(1, "a", null); val b = UserRef(2, "b", null)
        val post = ActivityItem(3, ActivityKind.TEXT, a, text = "oi", createdAt = 3, replyCount = 0, likeCount = 0, isLiked = false)
        val list = listOf(msg(1, a, b, 1), msg(2, a, b, 2, private = false), post)
        assertEquals(listOf(2, 3), ConversationRules.outsideChat(list).map { it.id })
    }
}
