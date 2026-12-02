package dev.viko.listaanimes.domain

import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.ActivityKind

/** Do feed de quem você segue: quem terminou (depois de [since]) algo que também está na sua lista. */
object FriendCompletions {
    /** [since] 0 = ainda sem ponto de partida (ex.: backup importado): não avisa o histórico, só marca o começo. */
    fun pick(items: List<ActivityItem>, myMediaIds: Set<Int>, me: Int?, since: Long): List<ActivityItem> =
        if (since <= 0) emptyList() else items.filter { a ->
            a.kind == ActivityKind.LIST && a.status?.startsWith("completed", ignoreCase = true) == true &&
                a.createdAt > since && a.user != null && a.user.id != me && a.media?.id in myMediaIds
        }.sortedByDescending { it.createdAt }
            .distinctBy { it.media?.id to it.user?.id }
}
