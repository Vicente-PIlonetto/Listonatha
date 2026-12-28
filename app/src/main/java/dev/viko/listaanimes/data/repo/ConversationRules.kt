package dev.viko.listaanimes.data.repo

/** Uma pessoa com quem há mensagens, com a mais nova. */
data class Conversation(val person: UserRef, val text: String, val mine: Boolean, val at: Long)

/** Mensagem e as respostas embaixo dela. */
data class ChatMessage(val item: ActivityItem, val replies: List<ReplyItem>)

/** Conversas 1 para 1, montadas com as mensagens do AniList (que têm um destinatário só). */
object ConversationRules {
    const val MIN = 2
    const val MAX = 10_000

    fun inbox(messages: List<ActivityItem>, me: Int): List<Conversation> = messages.sortedByDescending { it.createdAt }.mapNotNull { m ->
        val mine = m.user?.id == me
        val person = (if (mine) m.recipient else m.user)?.takeIf { it.id != me } ?: return@mapNotNull null
        Conversation(person, m.text.orEmpty(), mine, m.createdAt)
    }.distinctBy { it.person.id }

    /** Mensagens e as respostas dos dois embaixo delas, da mais velha para a mais nova. */
    fun lines(messages: List<ChatMessage>, me: Int, other: Int): List<ReplyItem> = messages.flatMap { (m, replies) ->
        listOf(ReplyItem(m.id, m.user, m.text.orEmpty(), m.createdAt, m.likeCount, m.isLiked, ofMessage = true, isPublic = !m.isPrivate)) +
            replies.filter { it.user?.id == me || it.user?.id == other }.map { it.copy(isPublic = !m.isPrivate) }
    }.distinctBy { it.ofMessage to it.id }.sortedBy { it.createdAt }

    /** [fresh] é a primeira página de novo: vale no trecho dela, e as mensagens mais velhas de [old] continuam. */
    fun merge(old: List<ChatMessage>, fresh: List<ChatMessage>): List<ChatMessage> {
        val oldest = fresh.minOfOrNull { it.item.id } ?: return emptyList()
        return fresh + old.filter { it.item.id < oldest }
    }

    /** Limites do AniList para uma mensagem. */
    fun canSend(text: String): Boolean = text.trim().length in MIN..MAX
}
