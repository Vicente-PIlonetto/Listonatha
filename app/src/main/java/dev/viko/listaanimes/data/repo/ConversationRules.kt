package dev.viko.listaanimes.data.repo

/** Uma pessoa com quem há mensagens, com a mais nova. */
@kotlinx.serialization.Serializable
data class Conversation(val person: UserRef, val text: String, val mine: Boolean, val at: Long)

/** Mensagem e as respostas embaixo dela. */
data class ChatMessage(val item: ActivityItem, val replies: List<ReplyItem>)

/** Conversas 1 para 1, montadas com as mensagens do AniList (que têm um destinatário só). */
object ConversationRules {
    const val MIN = 2
    const val MAX = 10_000

    /** [received] vem do AniList, que não lista o que mandei; [saved] é o que o app guardou das conversas abertas aqui. */
    fun inbox(received: List<ActivityItem>, saved: List<Conversation>, me: Int): List<Conversation> = (received.mapNotNull { m ->
        val mine = m.user?.id == me
        val person = (if (mine) m.recipient else m.user)?.takeIf { it.id != me } ?: return@mapNotNull null
        Conversation(person, m.text.orEmpty(), mine, m.createdAt)
    } + saved).sortedByDescending { it.at }.distinctBy { it.person.id }

    /** Guarda a última linha da conversa com [person]; vazia (tudo apagado), sai da lista. */
    fun remember(saved: List<Conversation>, person: UserRef, lines: List<ReplyItem>, me: Int): List<Conversation> {
        val last = lines.maxByOrNull { it.createdAt }
        return saved.filterNot { it.person.id == person.id } + listOfNotNull(last?.let { Conversation(person, it.text, it.user?.id == me, it.createdAt) })
    }

    /** Mensagens e as respostas dos dois embaixo delas, da mais velha para a mais nova. */
    fun lines(messages: List<ChatMessage>, me: Int, other: Int): List<ReplyItem> = messages.flatMap { (m, replies) ->
        listOf(ReplyItem(m.id, m.user, m.text.orEmpty(), m.createdAt, m.likeCount, m.isLiked, ofMessage = true, isPublic = !m.isPrivate)) +
            replies.filter { it.user?.id == me || it.user?.id == other }.map { it.copy(isPublic = !m.isPrivate) }
    }.distinctBy { it.ofMessage to it.id }.sortedBy { it.createdAt }

    /**
     * [fresh] é a primeira página de novo: vale no trecho dela, e as mensagens mais velhas de [old] continuam.
     * Cada lado da conversa vem em página própria, então o trecho é contado por pessoa.
     */
    fun merge(old: List<ChatMessage>, fresh: List<ChatMessage>): List<ChatMessage> {
        val oldest = fresh.groupBy { it.item.user?.id }.mapValues { (_, l) -> l.minOf { it.item.id } }
        return (fresh + old.filter { m -> oldest[m.item.user?.id]?.let { m.item.id < it } == true }).sortedByDescending { it.item.id }
    }

    private val TITLE_URL = Regex("""https?://(?:www\.)?anilist\.co/(?:anime|manga)/(\d+)\S*""")
    private val IMAGE = Regex("""img\d*%?\([^)]*\)|!\[[^\]]*]\([^)]*\)""")

    /** Obras citadas no texto. */
    fun titleIds(text: String): List<Int> = TITLE_URL.findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }.distinct().toList()

    /** Texto numa linha só, com o nome da obra no lugar do endereço ([title] enquanto o nome não chega). */
    fun preview(text: String, names: Map<Int, String>, title: String, image: String): String = text
        .replace(IMAGE) { image }
        .replace(TITLE_URL) { m -> names[m.groupValues[1].toIntOrNull()] ?: title }
        .replace(Regex("""\s+"""), " ").trim()

    /** As mensagens privadas ficam só em Conversas; o AniList as devolve no meio das atividades para quem participa. */
    fun outsideChat(items: List<ActivityItem>): List<ActivityItem> = items.filterNot { it.kind == ActivityKind.MESSAGE && it.isPrivate }

    /** Limites do AniList para uma mensagem. */
    fun canSend(text: String): Boolean = text.trim().length in MIN..MAX
}
