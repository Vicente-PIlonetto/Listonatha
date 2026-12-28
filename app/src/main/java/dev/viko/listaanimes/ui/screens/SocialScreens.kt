package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.buttonGlow
import dev.viko.listaanimes.ui.components.panel
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import dev.viko.listaanimes.i18n.t
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.repo.ActivityItem
import dev.viko.listaanimes.data.repo.LikeTarget
import dev.viko.listaanimes.data.repo.ReplyItem
import dev.viko.listaanimes.data.repo.UserProfileData
import dev.viko.listaanimes.data.repo.UserRef
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.ui.components.ActivityRow
import dev.viko.listaanimes.ui.components.Avatar
import androidx.compose.material.icons.outlined.Edit
import dev.viko.listaanimes.ui.components.enterAnimation
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.EntryRow
import dev.viko.listaanimes.ui.components.LikeButton
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.components.LocalViewerId
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.PosterRow
import dev.viko.listaanimes.ui.components.ReplyBar
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.StatusIcon
import dev.viko.listaanimes.ui.components.Tag
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.UserLine
import dev.viko.listaanimes.ui.components.UserRow
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import dev.viko.listaanimes.ui.theme.tinted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

/** Curtir com atualização otimista; desfaz se falhar. */
fun ActivityItem.toggled() = copy(isLiked = !isLiked, likeCount = likeCount + if (isLiked) -1 else 1)
fun ReplyItem.toggled() = copy(isLiked = !isLiked, likeCount = likeCount + if (isLiked) -1 else 1)

class FeedViewModel(private val c: AppContainer, following: Boolean, userId: Int? = null, postsOnly: Boolean = false) :
    PagedViewModel<ActivityItem>({ page -> c.social.feed(page, following, userId, postsOnly) }) {
    val message = MutableStateFlow<String?>(null)

    fun like(item: ActivityItem) = viewModelScope.launch {
        update { if (it.id == item.id) it.toggled() else it }
        try { c.social.toggleLike(item.id, LikeTarget.ACTIVITY) } catch (e: Exception) {
            update { if (it.id == item.id) item else it }
            message.value = t("Não foi possível curtir. Tente de novo.")
        }
    }

    fun post(text: String, onDone: () -> Unit) = viewModelScope.launch {
        try { c.social.postStatus(text); onDone(); refresh() } catch (e: Exception) {
            message.value = t("Não foi possível publicar. Tente de novo.")
        }
    }
}

@Composable
fun FeedList(vm: FeedViewModel, nav: Nav, header: @Composable () -> Unit = {}) {
    val items by vm.items.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val state = rememberLazyListState()
    LaunchedEffect(vm) { vm.start() }
    OnEndReached(state) { vm.nextPage() }
    dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), state = state) {
            item { header() }
            error?.let { item { MessageBar(it) } }
            message?.let { item { MessageBar(it, t("OK")) { vm.message.value = null } } }
            items(items, key = { it.id }) { a ->
                Column(Modifier.animateItem()) {
                    ActivityRow(
                        a, expanded = false,
                        onUser = { nav.profile(it.id) },
                        onMedia = { m, k -> nav.detail(m.id, k) },
                        onOpen = { nav.activity(a.id) },
                        onLike = { vm.like(a) },
                    )
                }
            }
            if (!loading && items.isEmpty() && error == null) item { EmptyState(t("Nenhuma atividade.")) }
            if (loading && !refreshing) item { dev.viko.listaanimes.ui.components.SkeletonActivities(if (items.isEmpty()) 6 else 1) }
        }
    }
}

@Composable
fun SocialScreen(nav: Nav) {
    val following = appViewModel(key = "feed-following") { FeedViewModel(it, following = true) }
    val global = appViewModel(key = "feed-global") { FeedViewModel(it, following = false) }
    val pager = androidx.compose.foundation.pager.rememberPagerState { 2 }
    var compose by remember { mutableStateOf(false) }
    val p = AppTheme.palette
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val profile by remember { c.media.observeCache("profile", dev.viko.listaanimes.data.repo.Profile.serializer()) }.collectAsStateWithLifecycle(initialValue = null)
    val style by c.settings.profileStyle.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.data.settings.ProfileStyle())
    val myAvatar = dev.viko.listaanimes.ui.components.resolveAvatar(ctx, style, profile?.avatar)
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Social")) {
            IconButton(onClick = nav::userSearch) { Icon(Icons.Outlined.PersonSearch, t("Buscar pessoas")) }
        }
        dev.viko.listaanimes.ui.components.PagerSegmented(pager, listOf(t("Seguindo"), t("Global")), Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 0) { page ->
            FeedList(if (page == 0) following else global, nav) {
                Column(Modifier.padding(top = 6.dp)) {
                    // Atalhos grandes: fórum e pessoas.
                    Row(Modifier.padding(horizontal = 12.dp).enterAnimation(0), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SocialShortcut(t("Fórum"), t("Tópicos e discussões"), Icons.Outlined.Forum, Modifier.weight(1f)) { nav.forum() }
                        SocialShortcut(t("Pessoas"), t("Buscar e seguir"), Icons.Outlined.PersonSearch, Modifier.weight(1f)) { nav.userSearch() }
                    }
                    // Escrever um status.
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).enterAnimation(1)
                            .panel(8.dp).clickable { compose = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(myAvatar, 34.dp, Modifier.clip(androidx.compose.foundation.shape.CircleShape))
                        Spacer(Modifier.width(12.dp))
                        Text(t("Escreva um status…"), color = p.textTertiary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.Edit, null, tint = p.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
    if (compose) PostStatusSheet(onDismiss = { compose = false }) { text ->
        (if (pager.currentPage == 0) following else global).post(text) { compose = false }
    }
}

/** Atalho do Social: cartão plano, ícone na cor de destaque, sem degradê nem marca d'água. */
@Composable
private fun SocialShortcut(
    title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier, onClick: () -> Unit,
) {
    val p = AppTheme.palette
    Row(
        modifier.panel(8.dp).pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = p.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.text)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = p.textSecondary, maxLines = 1)
        }
    }
}

@Composable
fun PostStatusSheet(onDismiss: () -> Unit, onPost: (String) -> Unit) {
    val p = AppTheme.palette
    var text by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp), containerColor = p.background, dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Novo status"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Segmented(listOf(t("Escrever"), t("Visualizar")), if (preview) 1 else 0, { preview = it == 1 })
            }
            Spacer(Modifier.height(12.dp))
            if (preview) Box(Modifier.height(200.dp)) { MarkdownView(text) }
            else OutlinedTextField(text, { text = it }, placeholder = { Text(t("Markdown, img(url), @usuário…")) },
                minLines = 6, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(4.dp))
            Spacer(Modifier.height(12.dp))
            Row {
                Spacer(Modifier.weight(1f))
                Button(
                    enabled = text.isNotBlank(), onClick = { onPost(text) }, shape = RoundedCornerShape(4.dp), modifier = Modifier.buttonGlow(text.isNotBlank()),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.background),
                ) { Text(t("Publicar")) }
            }
        }
    }
}

// ---------------- Atividade com respostas ----------------

class ActivityViewModel(private val c: AppContainer, val id: Int) : ViewModel() {
    val item = MutableStateFlow<ActivityItem?>(null)
    val replies = MutableStateFlow<List<ReplyItem>>(emptyList())
    val error = MutableStateFlow<String?>(null)
    val sending = MutableStateFlow(false)
    val deleted = MutableStateFlow(false)

    init { load() }

    fun load() = viewModelScope.launch {
        try { val (a, r) = c.social.activity(id); item.value = a; replies.value = r; error.value = null } catch (e: Exception) { error.value = e.toUserMessage() }
    }

    fun likeActivity() = viewModelScope.launch {
        val a = item.value ?: return@launch
        item.value = a.toggled()
        try { c.social.toggleLike(a.id, LikeTarget.ACTIVITY) } catch (e: Exception) { item.value = a; error.value = t("Não foi possível curtir. Tente de novo.") }
    }

    fun likeReply(r: ReplyItem) = viewModelScope.launch {
        replies.value = replies.value.map { if (it.id == r.id) it.toggled() else it }
        try { c.social.toggleLike(r.id, LikeTarget.ACTIVITY_REPLY) } catch (e: Exception) {
            replies.value = replies.value.map { if (it.id == r.id) r else it }; error.value = t("Não foi possível curtir. Tente de novo.")
        }
    }

    fun reply(text: String) = viewModelScope.launch {
        sending.value = true
        try {
            replies.value = replies.value + c.social.reply(id, text)
            item.value = item.value?.let { it.copy(replyCount = it.replyCount + 1) }
        } catch (e: Exception) { error.value = t("Não foi possível responder. Tente de novo.") } finally { sending.value = false }
    }

    fun deleteReply(r: ReplyItem) = viewModelScope.launch {
        try { c.social.deleteReply(r.id); replies.value = replies.value.filterNot { it.id == r.id } } catch (e: Exception) { error.value = t("Não foi possível apagar. Tente de novo.") }
    }

    /** Quem você segue, para sugerir no @ (uma página basta; quem está na conversa vem das respostas). */
    val following = MutableStateFlow<List<UserRef>>(emptyList())
    private var followingLoaded = false
    fun loadFollowing(me: Int?) {
        if (me == null || followingLoaded) return
        followingLoaded = true
        viewModelScope.launch { runCatching { c.social.follows(me, followers = false, page = 1).items }.onSuccess { following.value = it } }
    }

    fun deleteActivity() = viewModelScope.launch {
        try { c.social.deleteActivity(id); deleted.value = true } catch (e: Exception) { error.value = t("Não foi possível apagar. Tente de novo.") }
    }
}

@Composable
fun ActivityScreen(nav: Nav, id: Int) {
    val vm = appViewModel(key = "activity-$id") { ActivityViewModel(it, id) }
    val item by vm.item.collectAsStateWithLifecycle()
    val replies by vm.replies.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val sending by vm.sending.collectAsStateWithLifecycle()
    val deleted by vm.deleted.collectAsStateWithLifecycle()
    val following by vm.following.collectAsStateWithLifecycle()
    val me = LocalViewerId.current
    var confirm by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(deleted) { if (deleted) nav.back() }
    LaunchedEffect(me) { vm.loadFollowing(me) }

    val zone = remember { java.time.ZoneId.systemDefault() }
    val entries = remember(replies, me) { dev.viko.listaanimes.data.repo.ChatRules.entries(replies, me, java.time.LocalDate.now(zone), zone) }
    val inThread = remember(item, replies) { (replies.mapNotNull { it.user?.id } + listOfNotNull(item?.user?.id)).toSet() }
    val people = remember(item, replies, following) { listOfNotNull(item?.user) + replies.mapNotNull { it.user } + following }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // Abre (e responde) mostrando a resposta mais nova, como numa conversa.
    LaunchedEffect(entries.size) { if (entries.isNotEmpty()) listState.animateScrollToItem(entries.size) }

    Column(Modifier.fillMaxSize()) {
        TopBar(t("Atividade"), onBack = nav::back) {
            if (item?.user?.id != null && item?.user?.id == me) IconButton(onClick = { confirm = { vm.deleteActivity() } }) { Icon(Icons.Outlined.Delete, t("Apagar")) }
        }
        error?.let { MessageBar(it) }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 8.dp)) {
            item(key = "head") {
                item?.let { a ->
                    ActivityRow(a, expanded = true, onUser = { nav.profile(it.id) }, onMedia = { m, k -> nav.detail(m.id, k) }, onOpen = {}, onLike = vm::likeActivity)
                    ThinDivider()
                }
            }
            items(entries, key = { e ->
                when (e) {
                    is dev.viko.listaanimes.data.repo.ChatEntry.Day -> "d" + e.date
                    is dev.viko.listaanimes.data.repo.ChatEntry.Bubble -> "r" + e.reply.id
                }
            }) { e ->
                when (e) {
                    is dev.viko.listaanimes.data.repo.ChatEntry.Day -> DaySeparator(e)
                    is dev.viko.listaanimes.data.repo.ChatEntry.Bubble -> ChatBubble(
                        e, modifier = Modifier.animateItem(),
                        onUser = { nav.profile(it.id) }, onLike = { vm.likeReply(e.reply) },
                        onDelete = { confirm = { vm.deleteReply(e.reply) } },
                    )
                }
            }
        }
        if (item != null) ReplyBar(t("Responder"), sending, mentionPeople = people, inThread = inThread, me = me, onSend = vm::reply)
    }
    confirm?.let { action -> ConfirmDelete({ confirm = null }) { action(); confirm = null } }
}

@Composable
private fun DaySeparator(d: dev.viko.listaanimes.data.repo.ChatEntry.Day) {
    val p = AppTheme.palette
    val label = when (d.label) {
        dev.viko.listaanimes.data.repo.DayLabel.TODAY -> t("Hoje")
        dev.viko.listaanimes.data.repo.DayLabel.YESTERDAY -> t("Ontem")
        dev.viko.listaanimes.data.repo.DayLabel.DATE -> d.date.format(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))
    }
    Box(Modifier.fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
        Text(
            label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary,
            modifier = Modifier.panel(8.dp).padding(horizontal = 10.dp, vertical = 3.dp),
        )
    }
}

/**
 * Uma resposta como bolha: as suas à direita na cor de destaque, as dos outros à esquerda com foto e nome
 * no começo de cada grupo. Dois toques curtem; segurar apaga (só as suas).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(
    e: dev.viko.listaanimes.data.repo.ChatEntry.Bubble,
    modifier: Modifier = Modifier,
    onUser: (UserRef) -> Unit,
    onLike: () -> Unit,
    onDelete: () -> Unit,
) {
    val p = AppTheme.palette
    val r = e.reply
    val big = 18.dp; val small = 5.dp
    val shape = if (e.mine) RoundedCornerShape(big, if (e.firstOfRun) big else small, if (e.lastOfRun) small else small, big)
        else RoundedCornerShape(if (e.firstOfRun) big else small, big, big, if (e.lastOfRun) small else small)
    Row(
        modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = if (e.firstOfRun) 8.dp else 2.dp),
        horizontalArrangement = if (e.mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!e.mine) {
            Box(Modifier.width(36.dp)) {
                if (e.firstOfRun) Avatar(r.user?.avatar, 30.dp, Modifier.clickable { r.user?.let(onUser) })
            }
        }
        Column(
            Modifier.widthIn(max = 300.dp).clip(shape)
                .background(if (e.mine) p.accent.copy(alpha = 0.22f) else p.surfaceAlt)
                .combinedClickable(onClick = {}, onDoubleClick = onLike, onLongClick = if (e.mine) onDelete else null)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (e.firstOfRun && !e.mine) Text(
                r.user?.name.orEmpty(), style = MaterialTheme.typography.labelMedium, color = p.accent,
                modifier = Modifier.clickable { r.user?.let(onUser) },
            )
            MarkdownView(r.text)
            Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                LikeButton(r.isLiked, r.likeCount, onLike, dev.viko.listaanimes.ui.components.LikesSource(r.id, dev.viko.listaanimes.data.repo.LikeTarget.ACTIVITY_REPLY, onUser))
                Text(
                    java.time.Instant.ofEpochSecond(r.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalTime()
                        .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")),
                    style = Mono.style(11), color = p.textTertiary,
                )
            }
        }
    }
}

@Composable
fun ConfirmDelete(onDismiss: () -> Unit, onConfirm: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(t("Apagar?")) },
    text = { Text(t("Não dá para desfazer.")) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(t("Apagar")) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
    shape = RoundedCornerShape(6.dp),
)

@Composable
private fun ProfileTabs(selected: Int, onSelect: (Int) -> Unit) {
    val p = AppTheme.palette
    val tabs = listOf(
        Icons.Outlined.DynamicFeed to t("Atividade"),
        Icons.Outlined.ChatBubbleOutline to t("Postagens"),
        Icons.AutoMirrored.Outlined.ViewList to t("Lista"),
        Icons.Outlined.RateReview to t("Reviews"),
        Icons.Outlined.FavoriteBorder to t("Favoritos"),
        Icons.Outlined.Info to t("Sobre"),
        Icons.Outlined.EmojiEvents to t("Conquistas"),
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp)) {
        tabs.forEachIndexed { i, (icon, label) ->
            val sel = i == selected
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                    .background(if (sel) p.accent.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                    .clickable(onClickLabel = label) { onSelect(i) }.padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Só o ícone, maior; o nome fica para o leitor de tela.
                Icon(icon, label, tint = if (sel) p.accent else p.textTertiary, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun ProfileReviews(vm: UserReviewsViewModel, nav: Nav, mine: Boolean) {
    val items by vm.items.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val s = dev.viko.listaanimes.ui.components.LocalSettings.current
    val p = AppTheme.palette
    Column {
        error?.let { MessageBar(it) }
        val list = items
        when {
            list == null -> dev.viko.listaanimes.ui.components.SkeletonRows(3)
            list.isEmpty() -> EmptyState(t("Nenhuma review."))
            else -> list.forEach { row ->
                row.media?.let { Text(it.title(s.titleLanguage), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)) }
                ReviewRow(row.review, mine = mine) { nav.reviewRead(row.review.id) }
                ThinDivider()
            }
        }
        if (list != null && list.isNotEmpty() && vm.canLoadMore()) {
            TextButton(onClick = vm::nextPage, enabled = !loading, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(t("Carregar mais"), color = p.accent)
            }
        }
    }
}

@Composable
private fun ReplyRow(r: ReplyItem, mine: Boolean, onUser: (UserRef) -> Unit, onLike: () -> Unit, onDelete: () -> Unit) {
    val p = AppTheme.palette
    Row(Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp, top = 10.dp, bottom = 2.dp)) {
        Avatar(r.user?.avatar, 28.dp, Modifier.clickable { r.user?.let(onUser) })
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            UserLine(r.user, r.createdAt, onUser)
            MarkdownView(r.text, Modifier.padding(top = 2.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (mine) TextButton(onClick = onDelete) { Text(t("Apagar"), color = p.textTertiary, style = MaterialTheme.typography.labelMedium) }
                LikeButton(r.isLiked, r.likeCount, onLike, dev.viko.listaanimes.ui.components.LikesSource(r.id, dev.viko.listaanimes.data.repo.LikeTarget.ACTIVITY_REPLY, onUser))
            }
        }
    }
}

// ---------------- Perfil ----------------

class UserReviewsViewModel(private val c: AppContainer, private val userId: Int) : ViewModel() {
    val items = MutableStateFlow<List<dev.viko.listaanimes.data.db.ReviewWithMedia>?>(null)
    val error = MutableStateFlow<String?>(null)
    val loading = MutableStateFlow(false)
    private var page = 0
    private var hasNext = true

    fun canLoadMore() = hasNext

    fun nextPage() {
        if (loading.value || !hasNext) return
        loading.value = true
        viewModelScope.launch {
            try {
                val (rows, next) = c.reviews.ofUser(userId, page + 1)
                page++; hasNext = next
                items.value = (items.value.orEmpty() + rows).distinctBy { it.review.id }
                error.value = null
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.toUserMessage()
                if (items.value == null) items.value = emptyList()
            } finally { loading.value = false }
        }
    }
}

class ProfileViewModel(private val c: AppContainer, private val userId: Int?, private val name: String?) : ViewModel() {
    val profile = MutableStateFlow<UserProfileData?>(null)
    val error = MutableStateFlow<String?>(null)
    val list = MutableStateFlow<List<EntryWithMedia>?>(null)
    val listKind = MutableStateFlow(MediaKind.ANIME)
    private var feedVm: FeedViewModel? = null

    val follows = MutableStateFlow<Pair<Int, Int>?>(null)
    /** Compatibilidade comigo (animes + mangás juntos): (porcentagem, obras com nota dos dois). */
    val affinity = MutableStateFlow<Pair<Int?, Int>?>(null)

    private fun loadAffinity(otherId: Int) = viewModelScope.launch {
        if (c.auth.token() == null || otherId == c.settings.viewerIdNow()) return@launch
        runCatching {
            val pairs = MediaKind.entries.flatMap { k ->
                val mine = c.lists.observe(k).first().associateBy { it.entry.mediaId }
                c.social.userList(otherId, k).mapNotNull { t -> mine[t.entry.mediaId]?.let { it.entry.scoreRaw to t.entry.scoreRaw } }
            }
            affinity.value = dev.viko.listaanimes.domain.Compare.affinity(pairs) to pairs.count { it.first > 0 && it.second > 0 }
        }
    }

    /** Perfil secreto (easter egg): montado no app, nada de follow, feed ou lista no AniList. */
    // Abre pelo nome: a rota de perfil ignora ids <= 0.
    val secret = userId == dev.viko.listaanimes.data.repo.SecretProfile.ID || dev.viko.listaanimes.data.repo.SecretProfile.matches(name)

    init { load() }

    fun load() = viewModelScope.launch {
        if (secret) {
            profile.value = dev.viko.listaanimes.data.repo.SecretProfile.build(c)
            c.settings.foundEgg(dev.viko.listaanimes.domain.Egg.SECRET_PROFILE)
            follows.value = 0 to 0
            return@launch
        }
        try {
            val pr = c.social.profile(userId, name)
            profile.value = pr; error.value = null
            if (affinity.value == null) loadAffinity(pr.id)
            runCatching { follows.value = c.social.followCounts(pr.id) }
        } catch (e: Exception) { error.value = e.toUserMessage() }
    }

    fun loadList(kind: MediaKind) = viewModelScope.launch {
        val id = profile.value?.id ?: return@launch
        listKind.value = kind
        if (secret) { list.value = emptyList(); return@launch }
        list.value = null
        try { list.value = c.social.userList(id, kind) } catch (e: Exception) { error.value = e.toUserMessage(); list.value = emptyList() }
    }

    fun toggleFollow() = viewModelScope.launch {
        val pr = profile.value ?: return@launch
        profile.value = pr.copy(isFollowing = !pr.isFollowing)
        if (secret) return@launch
        try { profile.value = pr.copy(isFollowing = c.social.toggleFollow(pr.id)) } catch (e: Exception) {
            profile.value = pr; error.value = t("Não foi possível seguir. Tente de novo.")
        }
    }
}

@Composable
fun ProfileScreen(nav: Nav, userId: Int?, name: String?) {
    val vm = appViewModel(key = "profile-$userId-$name") { ProfileViewModel(it, userId, name) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val follows by vm.follows.collectAsStateWithLifecycle()
    val me = LocalViewerId.current
    val p = AppTheme.palette
    // Abre nos favoritos: é o que mais interessa a quem visita o perfil.
    var tab by remember { mutableStateOf(4) }
    val pr = profile
    if (pr == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar(name ?: t("Perfil"), onBack = nav::back)
            error?.let { MessageBar(it) } ?: dev.viko.listaanimes.ui.components.SkeletonProfile()
        }
        return
    }
    val feed = appViewModel(key = "feed-user-${pr.id}") { FeedViewModel(it, following = false, userId = pr.id) }
    val posts = appViewModel(key = "posts-user-${pr.id}") { FeedViewModel(it, following = false, userId = pr.id, postsOnly = true) }
    val reviews = appViewModel(key = "reviews-user-${pr.id}") { UserReviewsViewModel(it, pr.id) }
    val state = rememberLazyListState()
    val cc = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val myStyleTop by cc.settings.profileStyle.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.data.settings.ProfileStyle())
    val profileColor = (if (pr.id == me) dev.viko.listaanimes.data.settings.ProfileColor.byId(myStyleTop.colorId) else null)
        ?: dev.viko.listaanimes.data.settings.ProfileColor.fromAniList(pr.profileColor)
    val basePalette = AppTheme.palette
    val profilePalette = remember(profileColor, basePalette) {
        profileColor?.let { basePalette.tinted(androidx.compose.ui.graphics.Color(it.colors.first()), 0.06f) } ?: basePalette
    }

    androidx.compose.runtime.CompositionLocalProvider(dev.viko.listaanimes.ui.theme.LocalPalette provides profilePalette) {
    Column(Modifier.fillMaxSize().background(profilePalette.background)) {
        @Composable
        fun header() {
            val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val myStyle by c.settings.profileStyle.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.data.settings.ProfileStyle())
            val mine = pr.id == me
            val selos by c.selos.selos.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.domain.Selos.EMPTY)
            dev.viko.listaanimes.ui.components.ProfileHeader(
                selos = if (vm.secret) emptySet() else selos.of(pr.name),
                name = pr.name,
                avatar = if (mine) dev.viko.listaanimes.ui.components.resolveAvatar(ctx, myStyle, pr.avatar) else pr.avatar,
                banner = if (mine) dev.viko.listaanimes.ui.components.resolveBanner(ctx, myStyle, pr.banner) else pr.banner,
                color = if (mine) dev.viko.listaanimes.data.settings.ProfileColor.byId(myStyle.colorId) ?: dev.viko.listaanimes.data.settings.ProfileColor.fromAniList(pr.profileColor)
                    else dev.viko.listaanimes.data.settings.ProfileColor.fromAniList(pr.profileColor),
                animated = if (mine) myStyle.animatedBg else dev.viko.listaanimes.data.settings.AnimatedBg.NONE,
                subtitle = if (vm.secret) t("Perfil secreto") else if (pr.isFollower) t("Segue você") else null,
                top = {
                    IconButton(onClick = nav::back, colors = IconButtonDefaults.iconButtonColors(containerColor = p.background.copy(alpha = 0.7f))) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar"))
                    }
                },
                trailing = {
                    if (mine) TextButton(onClick = { nav.customize() }) { Text(t("Personalizar"), color = p.accent) }
                    // Só ícone: o texto "Seguindo" não cabia ao lado do nome. O nome do botão fica para leitores de tela.
                    else if (pr.isFollowing) androidx.compose.material3.OutlinedIconButton(
                        onClick = vm::toggleFollow, shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, p.divider),
                    ) { Icon(Icons.Filled.HowToReg, t("Seguindo"), tint = p.accent) }
                    else androidx.compose.material3.FilledIconButton(
                        onClick = vm::toggleFollow, shape = RoundedCornerShape(8.dp),
                        colors = androidx.compose.material3.IconButtonDefaults.filledIconButtonColors(containerColor = p.accent, contentColor = p.background),
                    ) { Icon(Icons.Outlined.PersonAddAlt1, t("Seguir")) }
                },
                below = {
                    dev.viko.listaanimes.ui.components.FollowStats(
                        follows?.first, follows?.second,
                        onFollowers = { nav.follows(pr.id, true) }, onFollowing = { nav.follows(pr.id, false) },
                    )
                },
            )
            Spacer(Modifier.height(12.dp))
            val pt = dev.viko.listaanimes.i18n.I18n.locale
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(8.dp))
                    .then(if (vm.secret) Modifier else Modifier.pressable(onClick = { nav.stats(pr.id) }))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Stat("${pr.animeCount}", "animes", if (vm.secret) null else ({ nav.userList(pr.id, pr.name, MediaKind.ANIME, pr.scoreSystem) }))
                Stat("%.1f".format(pt, pr.minutesWatched / 1440.0), t("dias"))
                Stat("${pr.mangaCount}", t("mangás"), if (vm.secret) null else ({ nav.userList(pr.id, pr.name, MediaKind.MANGA, pr.scoreSystem) }))
                Stat("${pr.chaptersRead}", t("capítulos"))
                if (!vm.secret) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, t("Estatísticas"), tint = p.textTertiary)
            }
            if (pr.id != me && !vm.secret) {
                val aff by vm.affinity.collectAsStateWithLifecycle()
                AffinityCard(aff, pr.name) { nav.compare(pr.id, pr.name) }
            }
            Spacer(Modifier.height(12.dp))
            error?.let { MessageBar(it) }
            // Seis abas de largura igual (ícone + nome), todas à vista, sem rolar.
            ProfileTabs(tab) {
                tab = it
                if (it == 2 && vm.list.value == null) vm.loadList(MediaKind.ANIME)
                if (it == 3 && !vm.secret && reviews.items.value == null) reviews.nextPage()
            }
            ThinDivider()
        }
        when (tab) {
            0, 1 -> if (vm.secret) LazyColumn(Modifier.fillMaxSize(), state = state) {
                item { header() }
                item { EmptyState(t("Nada por aqui. Só pirulito.")) }
            } else androidx.compose.runtime.key(tab) { FeedList(if (tab == 0) feed else posts, nav) { header() } }
            else -> LazyColumn(Modifier.fillMaxSize(), state = state) {
                item { header() }
                when (tab) {
                    2 -> item { ProfileList(vm, nav) }
                    3 -> item { if (vm.secret) EmptyState(t("Nenhuma review.")) else ProfileReviews(reviews, nav, mine = pr.id == me) }
                    4 -> item {
                        if (pr.favAnime.isNotEmpty()) { SectionHeader(t("Animes favoritos"), pr.favAnime.size, action2 = t("Ver todos"), onAction2 = { nav.favMedia(pr.id, anime = true) }); PosterRow(pr.favAnime, "pfa${pr.id}") { m, k -> nav.detail(m.id, k) } }
                        if (pr.favManga.isNotEmpty()) { SectionHeader(t("Mangás favoritos"), pr.favManga.size, action2 = t("Ver todos"), onAction2 = { nav.favMedia(pr.id, anime = false) }); PosterRow(pr.favManga, "pfm${pr.id}") { m, k -> nav.detail(m.id, k) } }
                        if (pr.favCharacters.isNotEmpty()) { SectionHeader(t("Personagens favoritos"), pr.favCharacters.size, action2 = t("Ver todos"), onAction2 = { nav.favCharacters(pr.id) }); dev.viko.listaanimes.ui.components.FavCharacterRow(pr.favCharacters) { nav.character(it) } }
                        if (pr.favAnime.isEmpty() && pr.favManga.isEmpty() && pr.favCharacters.isEmpty()) EmptyState(t("Nenhum favorito."))
                    }
                    5 -> item { if (pr.about.isBlank()) EmptyState(t("Sem descrição.")) else MarkdownView(pr.about, Modifier.padding(20.dp)) }
                    6 -> item {
                        if (vm.secret) EmptyState(t("Nada por aqui. Só pirulito."))
                        else {
                            val sel by dev.viko.listaanimes.ui.nav.LocalContainer.current.selos.selos.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.domain.Selos.EMPTY)
                            dev.viko.listaanimes.ui.components.ProfileAchievements(pr.id, mine = pr.id == me, followers = follows?.first, selos = sel.of(pr.name))
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
    }
}

@Composable
private fun Stat(value: String, label: String, onClick: (() -> Unit)? = null) {
    Column(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = Mono.style(16, FontWeight.Medium))
        Text(label, style = MaterialTheme.typography.labelSmall, color = AppTheme.palette.textSecondary)
    }
}

@Composable
private fun ProfileList(vm: ProfileViewModel, nav: Nav) {
    val list by vm.list.collectAsStateWithLifecycle()
    val kind by vm.listKind.collectAsStateWithLifecycle()
    val pr = vm.profile.collectAsStateWithLifecycle().value
    val s = dev.viko.listaanimes.ui.components.LocalSettings.current
    // As notas aparecem no formato que a pessoa usa no AniList.
    androidx.compose.runtime.CompositionLocalProvider(
        dev.viko.listaanimes.ui.components.LocalSettings provides s.copy(primaryScore = pr?.scoreSystem ?: s.primaryScore, secondaryScore = null, gridScore = false),
    ) {
    Column {
        Segmented(listOf(t("Anime"), t("Mangá")), kind.ordinal, { vm.loadList(MediaKind.entries[it]) }, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (pr != null) dev.viko.listaanimes.ui.components.LinkRow(
            if (kind == MediaKind.ANIME) t("Abrir lista completa de anime") else t("Abrir lista completa de mangá"),
        ) { nav.userList(pr.id, pr.name, kind, pr.scoreSystem) }
        val l = list
        if (l == null) { dev.viko.listaanimes.ui.components.SkeletonRows(5); return@Column }
        if (l.isEmpty()) EmptyState(t("Lista vazia ou privada."))
        dev.viko.listaanimes.ui.components.LocalSettings.current.statusOrder.forEach { st ->
            val group = l.filter { it.entry.status == st }.sortedByDescending { it.entry.updatedAt }
            if (group.isEmpty()) return@forEach
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 20.dp, top = 16.dp)) {
                StatusIcon(st, kind, AppTheme.palette.textSecondary)
                Spacer(Modifier.width(6.dp))
                Text(st.label(kind), style = MaterialTheme.typography.titleSmall)
                Text("  ${group.size}", style = Mono.style(13), color = AppTheme.palette.textSecondary)
            }
            group.forEach { row ->
                EntryRow(row.entry, row.media!!, null, showScore = true, showPlusOne = false, coverKey = null,
                    onClick = { nav.detail(row.entry.mediaId) }, onIncrement = {}, onSetProgress = {})
            }
        }
    }
}
}

// ---------------- Seguidores / seguindo / busca ----------------

class UsersViewModel(c: AppContainer, loader: suspend (Int) -> dev.viko.listaanimes.data.repo.Paged<UserRef>) : PagedViewModel<UserRef>(loader)

@Composable
fun FollowsScreen(nav: Nav, userId: Int, followers: Boolean) {
    val vm = appViewModel(key = "follows-$userId-$followers") { c -> UsersViewModel(c) { page -> c.social.follows(userId, followers, page) } }
    LaunchedEffect(Unit) { vm.start() }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (followers) t("Seguidores") else t("Seguindo"), onBack = nav::back)
        UserList(vm, nav)
    }
}

@Composable
private fun UserList(vm: UsersViewModel, nav: Nav) {
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val state = rememberLazyListState()
    OnEndReached(state) { vm.nextPage() }
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        error?.let { item { MessageBar(it) } }
        items(items, key = { it.id }) { u -> UserRow(u) { nav.profile(u.id) } }
        if (!loading && items.isEmpty() && error == null) item { EmptyState(t("Ninguém aqui.")) }
    }
}

@Composable
fun UserSearchScreen(nav: Nav) {
    var q by remember { mutableStateOf("") }
    var applied by remember { mutableStateOf("") }
    LaunchedEffect(q) { kotlinx.coroutines.delay(450); applied = q.trim() }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Buscar usuários"), onBack = nav::back)
        OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text(t("Nome de usuário")) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), shape = RoundedCornerShape(4.dp))
        if (dev.viko.listaanimes.data.repo.SecretProfile.matches(applied)) {
            UserRow(dev.viko.listaanimes.data.repo.SecretProfile.ref) { nav.profileByName(dev.viko.listaanimes.data.repo.SecretProfile.NAME) }
            ThinDivider()
        }
        if (applied.length < 2) EmptyState(t("Digite pelo menos duas letras."))
        else {
            val vm = appViewModel(key = "users-$applied") { c -> UsersViewModel(c) { page -> c.social.searchUsers(applied, page) } }
            LaunchedEffect(applied) { vm.start() }
            UserList(vm, nav)
        }
    }
}

/**
 * Compatibilidade com a pessoa do perfil: anel com a porcentagem e o que ela quer dizer.
 * Sem obras suficientes com nota dos dois, vira só o atalho para comparar as listas.
 */
@Composable
private fun AffinityCard(aff: Pair<Int?, Int>?, name: String, onOpen: () -> Unit) {
    val p = AppTheme.palette
    val pct = aff?.first
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()
            .panel(8.dp).pressable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val sweep by androidx.compose.animation.core.animateFloatAsState((pct ?: 0) / 100f, androidx.compose.animation.core.tween(900), label = "afinidade")
        val ring = p.divider; val fill = p.accent
        Box(Modifier.size(48.dp).drawBehind {
            val st = androidx.compose.ui.graphics.drawscope.Stroke(5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawArc(ring, 0f, 360f, false, style = st)
            drawArc(fill, -90f, 360f * sweep, false, style = st)
        }, contentAlignment = Alignment.Center) {
            Text(if (pct != null) "$pct" else "?", style = dev.viko.listaanimes.ui.theme.Mono.style(15, androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (pct != null) p.accent else p.textTertiary)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(
                when {
                    aff == null -> t("Calculando compatibilidade…")
                    pct == null -> t("Comparar listas")
                    else -> t("Você e {0} combinam {1}%", name, pct)
                },
                style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                when {
                    aff == null -> t("Cruzando as notas das duas listas.")
                    pct == null -> t("Poucas obras com nota dos dois para calcular.")
                    else -> t("{0} · {1} obras com nota dos dois", affinityLabel(pct), aff.second)
                },
                style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.textTertiary)
    }
}

private fun affinityLabel(pct: Int): String = when {
    pct >= 85 -> t("Almas gêmeas")
    pct >= 70 -> t("Gostos parecidos")
    pct >= 50 -> t("Às vezes concordam")
    else -> t("Gostos bem diferentes")
}
