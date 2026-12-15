package dev.viko.listaanimes.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

/** Notificações separadas por tipo, episódios novos no topo e curtidas na mesma coisa juntas. */
class NotificationRulesTest {
    private fun u(id: Int) = UserRef(id, "u$id", null)
    private fun n(id: Int, kind: String, type: String?, at: Long, user: Int? = null, activity: Int? = null, thread: Int? = null) =
        AppNotification(id, kind, "t$id", at, user = user?.let(::u), activityId = activity, threadId = thread, type = type)

    private val airingOld = n(1, "AIRING", "AiringNotification", 100)
    private val airingNew = n(2, "AIRING", "AiringNotification", 900)
    private val like1 = n(3, "SOCIAL", "ActivityLikeNotification", 800, user = 10, activity = 55)
    private val like2 = n(4, "SOCIAL", "ActivityLikeNotification", 850, user = 11, activity = 55)
    private val likeOther = n(5, "SOCIAL", "ActivityLikeNotification", 700, user = 12, activity = 66)
    private val reply = n(6, "SOCIAL", "ActivityReplyNotification", 950, user = 13, activity = 55)
    private val follow = n(7, "SOCIAL", "FollowingNotification", 600, user = 14)
    private val forum = n(8, "SOCIAL", "ThreadCommentReplyNotification", 500, user = 15, thread = 9)
    private val forumLike = n(9, "SOCIAL", "ThreadCommentLikeNotification", 400, user = 16, thread = 9)
    private val related = n(10, "RELATED", null, 300)
    private val all = listOf(airingOld, airingNew, like1, like2, likeOther, reply, follow, forum, forumLike, related)

    @Test fun groupsByType() {
        assertEquals(NotificationGroup.EPISODES, NotificationRules.group(airingNew))
        assertEquals(NotificationGroup.REACTIONS, NotificationRules.group(like1))
        assertEquals(NotificationGroup.REACTIONS, NotificationRules.group(forumLike))
        assertEquals(NotificationGroup.REPLIES, NotificationRules.group(reply))
        assertEquals(NotificationGroup.FOLLOWS, NotificationRules.group(follow))
        assertEquals(NotificationGroup.FORUM, NotificationRules.group(forum))
        assertEquals(NotificationGroup.UPDATES, NotificationRules.group(related))
    }

    /** Notificação guardada por versões antigas (sem tipo) não quebra: aparece só em "Todas". */
    @Test fun unknownSocialTypeOnlyInAll() {
        val old = n(20, "SOCIAL", null, 100, user = 1)
        assertEquals(NotificationGroup.OTHER, NotificationRules.group(old))
        assertEquals(1, NotificationRules.items(listOf(old), NotificationGroup.ALL, seenAt = 0).size)
    }

    @Test fun unreadEpisodesFirstThenNewest() {
        val ids = NotificationRules.items(all, NotificationGroup.ALL, seenAt = 500).map { it.main.id }
        assertEquals(2, ids.first())
        // depois do episódio não lido: mais novo primeiro (6 resposta 950, 4 curtidas 850, ...)
        assertEquals(listOf(2, 6, 4, 5, 7, 8, 9, 10, 1), ids)
    }

    @Test fun likesOnSameActivityCollapse() {
        val items = NotificationRules.items(all, NotificationGroup.REACTIONS, seenAt = 0)
        val onActivity55 = items.single { it.main.activityId == 55 }
        assertEquals(4, onActivity55.main.id)
        assertEquals(listOf(11, 10), onActivity55.users.map { it.id })
        assertEquals(3, items.size)
    }

    @Test fun unreadCountPerGroup() {
        val counts = NotificationRules.unreadCounts(all, seenAt = 750)
        assertEquals(1, counts[NotificationGroup.EPISODES])
        assertEquals(1, counts[NotificationGroup.REACTIONS]) // as duas curtidas viram um item
        assertEquals(1, counts[NotificationGroup.REPLIES])
        assertEquals(3, counts[NotificationGroup.ALL])
    }
}
