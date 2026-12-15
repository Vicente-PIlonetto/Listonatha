package dev.viko.listaanimes.data.repo

enum class NotificationGroup { ALL, EPISODES, REACTIONS, REPLIES, FOLLOWS, FORUM, UPDATES, OTHER }

/** Um item da tela: a notificação principal e, se for curtida juntada, quem curtiu (mais recente primeiro). */
data class NotificationItem(val main: AppNotification, val users: List<UserRef>, val unread: Boolean)

/** Separa as notificações por tipo, junta curtidas na mesma coisa e põe episódios novos no topo. */
object NotificationRules {
    private val reactions = setOf("ActivityLikeNotification", "ActivityReplyLikeNotification", "ThreadCommentLikeNotification", "ThreadLikeNotification")
    private val replies = setOf("ActivityMessageNotification", "ActivityMentionNotification", "ActivityReplyNotification", "ActivityReplySubscribedNotification")
    private val forum = setOf("ThreadCommentMentionNotification", "ThreadCommentReplyNotification", "ThreadCommentSubscribedNotification")

    fun group(n: AppNotification): NotificationGroup = when {
        n.kind == "AIRING" -> NotificationGroup.EPISODES
        n.kind == "RELATED" || n.kind == "DATA_CHANGE" -> NotificationGroup.UPDATES
        n.type in reactions -> NotificationGroup.REACTIONS
        n.type in replies -> NotificationGroup.REPLIES
        n.type in forum -> NotificationGroup.FORUM
        n.type == "FollowingNotification" -> NotificationGroup.FOLLOWS
        else -> NotificationGroup.OTHER
    }

    /** Curtidas do mesmo tipo na mesma atividade ou tópico viram um item. */
    private fun collapseKey(n: AppNotification): String? =
        if (n.type in reactions) "${n.type}:${n.activityId ?: ""}:${n.threadId ?: ""}" else null

    private fun build(list: List<AppNotification>, seenAt: Long): List<NotificationItem> {
        val byKey = LinkedHashMap<String, MutableList<AppNotification>>()
        list.sortedByDescending { it.createdAt }.forEach { n ->
            byKey.getOrPut(collapseKey(n) ?: "id:${n.id}") { mutableListOf() } += n
        }
        return byKey.values.map { g ->
            NotificationItem(main = g.first(), users = g.mapNotNull { it.user }.distinctBy { it.id }, unread = g.first().createdAt > seenAt)
        }
    }

    fun items(list: List<AppNotification>, filter: NotificationGroup, seenAt: Long): List<NotificationItem> {
        val chosen = if (filter == NotificationGroup.ALL) list else list.filter { group(it) == filter }
        val built = build(chosen, seenAt)
        // Episódio novo ainda não visto vai para o topo; o resto, do mais novo ao mais antigo.
        val (top, rest) = built.partition { it.unread && group(it.main) == NotificationGroup.EPISODES }
        return top + rest
    }

    fun unreadCounts(list: List<AppNotification>, seenAt: Long): Map<NotificationGroup, Int> {
        val unread = build(list, seenAt).filter { it.unread }
        return unread.groupingBy { group(it.main) }.eachCount() + (NotificationGroup.ALL to unread.size)
    }
}
