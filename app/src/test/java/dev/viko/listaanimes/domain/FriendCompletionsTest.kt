package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.ActivityKind
import dev.viko.listaanimes.data.repo.UserRef
import org.junit.Assert.assertEquals
import org.junit.Test

class FriendCompletionsTest {
    private val jean = UserRef(7, "Jean", null)
    private fun act(id: Int, status: String?, mediaId: Int, at: Long, user: UserRef? = jean, kind: ActivityKind = ActivityKind.LIST) =
        ActivityItem(id, kind, user, status = status, media = Media(id = mediaId, kind = MediaKind.ANIME), createdAt = at, replyCount = 0, likeCount = 0, isLiked = false)

    private fun pick(items: List<ActivityItem>, since: Long = 100) =
        FriendCompletions.pick(items, myMediaIds = setOf(1, 2), me = 99, since = since).map { it.id }

    @Test fun completedOnMyList() = assertEquals(listOf(10), pick(listOf(act(10, "completed", 1, 200))))
    @Test fun notOnMyList() = assertEquals(emptyList<Int>(), pick(listOf(act(10, "completed", 5, 200))))
    @Test fun olderThanSince() = assertEquals(emptyList<Int>(), pick(listOf(act(10, "completed", 1, 50))))
    @Test fun otherStatus() = assertEquals(emptyList<Int>(), pick(listOf(act(10, "watched episode", 1, 200))))
    @Test fun myOwnActivity() = assertEquals(emptyList<Int>(), pick(listOf(act(10, "completed", 1, 200, user = UserRef(99, "eu", null)))))
    @Test fun oneMessagePerMedia() = assertEquals(listOf(11), pick(listOf(act(11, "completed", 1, 300), act(10, "completed", 1, 200))))
    @Test fun noBaselineMeansNothing() = assertEquals(emptyList<Int>(), pick(listOf(act(10, "completed", 1, 200)), since = 0))
}
