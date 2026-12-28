package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.nav.LocalContainer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.ChatEntry
import dev.viko.listaanimes.data.repo.ChatMessage
import dev.viko.listaanimes.data.repo.ChatRules
import dev.viko.listaanimes.data.repo.Conversation
import dev.viko.listaanimes.data.repo.ConversationRules
import dev.viko.listaanimes.data.repo.LikeTarget
import dev.viko.listaanimes.data.repo.ReplyItem
import dev.viko.listaanimes.data.repo.UserRef
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.AppRefreshBox
import dev.viko.listaanimes.ui.components.Avatar
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalViewerId
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.ReplyBar
import dev.viko.listaanimes.ui.components.SkeletonRows
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.timeAgo
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// ---------------- Conversas ----------------

class InboxViewModel(private val c: AppContainer, private val me: Int) : ViewModel() {
    /** Null até a primeira resposta. */
    val list = MutableStateFlow<List<Conversation>?>(null)
    val following = MutableStateFlow<List<UserRef>>(emptyList())
    val refreshing = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    init { viewModelScope.launch { try { following.value = c.social.follows(me, followers = false, page = 1).items } catch (e: CancellationException) { throw e } catch (_: Exception) { } } }

    fun load(pulled: Boolean = false) = viewModelScope.launch {
        refreshing.value = pulled
        try { list.value = c.social.inbox(me); error.value = null } catch (e: CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() } finally { refreshing.value = false }
    }
}

/** Aba Conversas: quem você segue em cima, para começar uma, e as conversas embaixo. */
@Composable
fun InboxContent(nav: Nav) {
    val p = AppTheme.palette
    val me = LocalViewerId.current
    Column(Modifier.fillMaxSize()) {
        if (me == null) { SkeletonRows(6); return@Column }
        val vm = appViewModel(key = "inbox-$me") { InboxViewModel(it, me) }
        val list by vm.list.collectAsStateWithLifecycle()
        val following by vm.following.collectAsStateWithLifecycle()
        val refreshing by vm.refreshing.collectAsStateWithLifecycle()
        val error by vm.error.collectAsStateWithLifecycle()
        // Voltando de uma conversa, a lista mostra a última mensagem.
        LaunchedEffect(vm) { vm.load() }
        error?.let { MessageBar(it) }
        AppRefreshBox(isRefreshing = refreshing, onRefresh = { vm.load(pulled = true) }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                if (following.isNotEmpty()) item(key = "seguindo") {
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(following, key = { it.id }) { u ->
                            dev.viko.listaanimes.ui.components.PersonTile(u) { nav.chat(u) }
                        }
                    }
                    ThinDivider()
                }
                val rows = list
                if (rows == null) { if (error == null) item { SkeletonRows(5) } }
                else if (rows.isEmpty()) item { EmptyState(t("Nenhuma conversa ainda. Toque em alguém para começar.")) }
                else items(rows, key = { it.person.id }) { r ->
                    Row(Modifier.fillMaxWidth().clickable { nav.chat(r.person) }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(r.person.avatar, 48.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(r.person.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val line = previewText(r.text)
                            Text(if (r.mine) t("Você: {0}", line) else line, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(timeAgo(r.at), style = Mono.style(11), color = p.textTertiary)
                    }
                }
            }
        }
    }
}

/** Uma linha do texto: a obra aparece pelo nome (que chega do AniList se não estiver no aparelho). */
@Composable
private fun previewText(text: String): String {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val image = t("Imagem"); val title = t("Obra")
    val names by androidx.compose.runtime.produceState(emptyMap<Int, String>(), text, s.titleLanguage, s.showAdult) {
        ConversationRules.titleIds(text).forEach { id ->
            val m = try { c.media.card(id) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
            if (m != null && (!m.isAdult || s.showAdult)) value = value + (id to m.title(s.titleLanguage))
        }
    }
    return remember(text, names, image, title) { ConversationRules.preview(text, names, title, image) }
}

// ---------------- Uma conversa ----------------

class ChatViewModel(private val c: AppContainer, private val me: Int, private val other: Int, private val name: String, title: String?) : ViewModel() {
    /** Obra escolhida para ir na próxima mensagem. */
    val title = MutableStateFlow(title)
    val messages = MutableStateFlow<List<ChatMessage>?>(null)
    val hasOlder = MutableStateFlow(false)
    val sending = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** Texto que não foi enviado: volta para o campo. */
    val unsent = MutableStateFlow<String?>(null)
    private var page = 1
    private var loadingOlder = false

    suspend fun load() {
        try {
            val r = c.social.conversation(me, other, 1)
            if (page == 1) hasOlder.value = r.hasNext
            messages.value = ConversationRules.merge(messages.value.orEmpty(), r.items)
            keep()
            error.value = null
        } catch (e: CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() }
    }

    private suspend fun keep() {
        val all = messages.value ?: return
        val person = all.firstNotNullOfOrNull { m -> m.item.user?.takeIf { it.id == other } ?: m.item.recipient?.takeIf { it.id == other } } ?: UserRef(other, name, null)
        c.social.remember(me, person, ConversationRules.lines(all, me, other))
    }

    fun older() = viewModelScope.launch {
        if (loadingOlder) return@launch
        loadingOlder = true
        try {
            val r = c.social.conversation(me, other, page + 1)
            page++
            messages.value = (messages.value.orEmpty() + r.items).distinctBy { it.item.id }
            hasOlder.value = r.hasNext
        } catch (e: CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() } finally { loadingOlder = false }
    }

    fun send(typed: String) = viewModelScope.launch {
        unsent.value = null
        val url = title.value
        // O link sozinho na última linha: aqui e no site ele vira um cartão.
        val text = listOfNotNull(typed.ifBlank { null }, url).joinToString("\n")
        if (!ConversationRules.canSend(text)) { unsent.value = typed; error.value = t("O AniList pede de {0} a {1} caracteres.", ConversationRules.MIN, ConversationRules.MAX); return@launch }
        sending.value = true
        try {
            // Aparece na hora, sem esperar a próxima consulta.
            c.social.sendMessage(other, text)?.let { m -> messages.value = (listOf(ChatMessage(m, emptyList())) + messages.value.orEmpty()).distinctBy { it.item.id } }
        } catch (e: CancellationException) { throw e } catch (e: Exception) {
            unsent.value = typed; error.value = e.toUserMessage(); return@launch
        } finally { sending.value = false }
        title.compareAndSet(url, null)
        load()
    }

    fun like(r: ReplyItem) = viewModelScope.launch {
        flip(r)
        try { c.social.toggleLike(r.id, if (r.ofMessage) LikeTarget.ACTIVITY else LikeTarget.ACTIVITY_REPLY) } catch (e: CancellationException) { throw e } catch (e: Exception) {
            flip(r); error.value = t("Não foi possível curtir. Tente de novo.")
        }
    }

    private fun flip(r: ReplyItem) {
        messages.value = messages.value?.map { m ->
            if (r.ofMessage) { if (m.item.id == r.id) m.copy(item = m.item.toggled()) else m }
            else m.copy(replies = m.replies.map { if (it.id == r.id) it.toggled() else it })
        }
    }

    fun delete(r: ReplyItem) = viewModelScope.launch {
        try {
            if (r.ofMessage) c.social.deleteActivity(r.id) else c.social.deleteReply(r.id)
            messages.value = if (r.ofMessage) messages.value?.filterNot { it.item.id == r.id } else messages.value?.map { m -> m.copy(replies = m.replies.filterNot { it.id == r.id }) }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { error.value = t("Não foi possível apagar. Tente de novo.") }
    }
}

/** Conversa com uma pessoa: o que sai daqui é sempre mensagem privada do AniList. */
@Composable
fun ChatScreen(nav: Nav, other: Int, name: String, title: String? = null) {
    val p = AppTheme.palette
    val me = LocalViewerId.current
    Column(Modifier.fillMaxSize()) {
        TopBar(name, onBack = nav::back) {
            IconButton(onClick = { nav.profile(other) }) { Icon(Icons.Outlined.AccountCircle, t("Ver perfil")) }
        }
        if (me == null) { SkeletonRows(6); return@Column }
        val vm = appViewModel(key = "chat-$me-$other") { ChatViewModel(it, me, other, name, title) }
        val messages by vm.messages.collectAsStateWithLifecycle()
        val older by vm.hasOlder.collectAsStateWithLifecycle()
        val sending by vm.sending.collectAsStateWithLifecycle()
        val error by vm.error.collectAsStateWithLifecycle()
        val unsent by vm.unsent.collectAsStateWithLifecycle()
        val picked by vm.title.collectAsStateWithLifecycle()
        var picking by remember { mutableStateOf(false) }
        var confirm by remember { mutableStateOf<ReplyItem?>(null) }
        val owner = LocalLifecycleOwner.current
        // O AniList não avisa na hora: com a conversa aberta, olha de novo a cada 30 s (o limite de pedidos é baixo).
        LaunchedEffect(vm, owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { while (true) { vm.load(); delay(30_000) } } }

        val zone = remember { java.time.ZoneId.systemDefault() }
        // De baixo para cima, como em qualquer conversa: abre na mais nova e as antigas entram no alto sem pular.
        val entries = remember(messages, me) { ChatRules.entries(ConversationRules.lines(messages.orEmpty(), me, other), me, java.time.LocalDate.now(zone), zone).asReversed() }
        val state = rememberLazyListState()
        val newest = (entries.firstOrNull() as? ChatEntry.Bubble)?.reply
        LaunchedEffect(newest?.id) { if (newest != null && (newest.user?.id == me || state.firstVisibleItemIndex <= 2)) state.animateScrollToItem(0) }

        error?.let { MessageBar(it) }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (messages == null && error == null) SkeletonRows(6)
            LazyColumn(Modifier.fillMaxSize(), state = state, reverseLayout = true, contentPadding = PaddingValues(vertical = 8.dp)) {
                items(entries, key = { e ->
                    when (e) {
                        is ChatEntry.Day -> "d" + e.date
                        is ChatEntry.Bubble -> (if (e.reply.ofMessage) "m" else "r") + e.reply.id
                    }
                }) { e ->
                    when (e) {
                        is ChatEntry.Day -> DaySeparator(e)
                        is ChatEntry.Bubble -> ChatBubble(
                            e, modifier = Modifier.animateItem(), showName = false,
                            onUser = { nav.profile(it.id) }, onLike = { vm.like(e.reply) }, onDelete = { confirm = e.reply },
                        )
                    }
                }
                if (older) item(key = "antigas") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TextButton(onClick = { vm.older() }) { Text(t("Mensagens anteriores"), color = p.accent) } }
                } else if (messages != null) item(key = "inicio") {
                    Text(
                        t("Só você e {0} veem as mensagens enviadas por aqui.", name), style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 24.dp),
                    )
                }
            }
        }
        val card = picked
        val cardId = card?.substringAfterLast('/')?.toIntOrNull()
        ReplyBar(
            t("Mensagem"), sending, restore = unsent, onTitle = { picking = true },
            attachment = if (card == null || cardId == null) null else ({
                dev.viko.listaanimes.ui.components.TitleCard(cardId, card, Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp)) {
                    IconButton(onClick = { vm.title.value = null }) { Icon(Icons.Outlined.Close, t("Remover")) }
                }
            }),
            onSend = { vm.send(it) },
        )
        if (picking) CuratedAddPanel(emptySet(), onToggle = { vm.title.value = it.url; picking = false }, onDismiss = { picking = false })
        confirm?.let { r -> ConfirmDelete({ confirm = null }) { vm.delete(r); confirm = null } }
    }
}
