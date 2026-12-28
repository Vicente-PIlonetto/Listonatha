package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.panel
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.drawBehind

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.border
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.heightIn
import dev.viko.listaanimes.i18n.t
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.repo.AppNotification
import dev.viko.listaanimes.data.repo.Profile
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.score.Scores
import dev.viko.listaanimes.domain.score.SpecialGrade
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.enterAnimation
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.NewDot
import dev.viko.listaanimes.ui.components.PosterRow
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.nowEpoch
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

class YouViewModel(private val c: AppContainer) : ViewModel() {
    val profile = c.media.observeCache("profile", Profile.serializer()).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val entries = c.lists.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favAnime = c.db.media().observeFavourites(MediaKind.ANIME).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val favManga = c.db.media().observeFavourites(MediaKind.MANGA).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val refreshing = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    /** Seguidores e seguindo. */
    val follows = MutableStateFlow<Pair<Int, Int>?>(null)

    init { loadFollows() }

    private fun loadFollows() = viewModelScope.launch {
        val id = c.settings.viewerIdNow() ?: profile.first { it != null }?.id ?: return@launch
        runCatching { follows.value = c.social.followCounts(id) }
    }

    fun refresh() = viewModelScope.launch {
        refreshing.value = true
        try { c.lists.fullSync(); error.value = null; loadFollows() } catch (e: Exception) { error.value = SYNC_ERROR } finally { refreshing.value = false }
    }
}

/** Média local das notas (0–100), para mostrar no meu sistema. */
fun meanRaw(entries: List<EntryWithMedia>, kind: MediaKind): Int? =
    entries.filter { it.entry.kind == kind && it.entry.scoreRaw > 0 }.map { it.entry.scoreRaw }.takeIf { it.isNotEmpty() }?.average()?.toInt()

@Composable
fun YouScreen(nav: Nav) {
    val vm = appViewModel { YouViewModel(it) }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val favAnime by vm.favAnime.collectAsStateWithLifecycle()
    val favManga by vm.favManga.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val follows by vm.follows.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    val p = AppTheme.palette
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val style by c.settings.profileStyle.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.data.settings.ProfileStyle())
    val pt = dev.viko.listaanimes.i18n.I18n.locale
    // Cabeçalho e números no primeiro quadro; bio, favoritos e atalhos nos seguintes (abrir a aba sem tranco).
    val stage = dev.viko.listaanimes.ui.components.rememberStage(2)

    dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "head") {
                val a = entries.count { it.entry.kind == MediaKind.ANIME }
                val m = entries.count { it.entry.kind == MediaKind.MANGA }
                val selos by c.selos.selos.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.domain.Selos.EMPTY)
                dev.viko.listaanimes.ui.components.ProfileHeader(
                    selos = dev.viko.listaanimes.ui.components.withPlatinum(selos.of(profile?.name), profile?.id),
                    name = profile?.name ?: t("Você"),
                    avatar = dev.viko.listaanimes.ui.components.resolveAvatar(ctx, style, profile?.avatar),
                    banner = dev.viko.listaanimes.ui.components.resolveBanner(ctx, style, profile?.banner),
                    color = dev.viko.listaanimes.data.settings.ProfileColor.byId(style.colorId),
                    animated = style.animatedBg,
                    subtitle = t("{0} animes · {1} mangás", a, m),
                    // Canto de cima à direita: só o troféu, leva às conquistas.
                    top = {
                        Spacer(Modifier.weight(1f))
                        profile?.let { pr ->
                            androidx.compose.material3.IconButton(
                                onClick = { nav.achievements() },
                                modifier = Modifier.padding(4.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.28f)),
                            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.EmojiEvents, t("Conquistas"), tint = androidx.compose.ui.graphics.Color.White) }
                        }
                    },
                    trailing = {
                        androidx.compose.material3.FilledTonalIconButton(
                            onClick = { nav.customize() },
                            colors = androidx.compose.material3.IconButtonDefaults.filledTonalIconButtonColors(containerColor = p.accent.copy(alpha = 0.18f), contentColor = p.accent),
                        ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Palette, t("Personalizar")) }
                    },
                    below = {
                        profile?.let { pr ->
                            dev.viko.listaanimes.ui.components.FollowStats(
                                follows?.first, follows?.second,
                                onFollowers = { nav.follows(pr.id, true) }, onFollowing = { nav.follows(pr.id, false) },
                            )
                        }
                    },
                )
                error?.let { MessageBar(it) }
            }
            item(key = "stats") {
                val pr = profile
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).enterAnimation(1), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(t("Dias assistidos"), pr?.let { "%.1f".format(pt, it.minutesWatched / 1440.0) }, androidx.compose.material.icons.Icons.Outlined.Schedule, Modifier.weight(1f))
                        StatTile(t("Episódios"), pr?.episodesWatched?.toString(), androidx.compose.material.icons.Icons.Outlined.PlayCircle, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(t("Capítulos"), pr?.chaptersRead?.toString(), androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook, Modifier.weight(1f))
                        StatTile(t("Volumes"), pr?.volumesRead?.toString(), androidx.compose.material.icons.Icons.Outlined.CollectionsBookmark, Modifier.weight(1f))
                    }
                    Row(
                        Modifier.fillMaxWidth().panel(8.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(t("Média anime"), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                            meanRaw(entries, MediaKind.ANIME)?.let { ScoreView(it, null, s.primaryScore, s.secondaryScore, ScoreSize.Normal) } ?: Dash()
                        }
                        Column(Modifier.weight(1f)) {
                            Text(t("Média mangá"), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
                            meanRaw(entries, MediaKind.MANGA)?.let { ScoreView(it, null, s.primaryScore, s.secondaryScore, ScoreSize.Normal) } ?: Dash()
                        }
                    }
                    if (pr != null) Row(
                        Modifier.fillMaxWidth().panel(8.dp)
                            .clickable { nav.stats(pr.id) }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.BarChart, null, tint = p.accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(t("Ver estatísticas"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.textTertiary)
                    }
                    if (pr != null) RecapEntry(nav)
                }
            }
            if (stage >= 1) item(key = "bio") { BioCard(profile) }
            val chars = profile?.favCharacters.orEmpty()
            if (stage >= 2 && chars.isNotEmpty() && style.showFavCharacters) item(key = "fc") {
                var edit by remember { androidx.compose.runtime.mutableStateOf(false) }
                val shown = chars.filter { it.id !in style.hiddenCharacters }
                SectionHeader(t("Personagens favoritos"), shown.size, action = t("editar"), onAction = { edit = true }, action2 = profile?.id?.let { t("Ver todos") }, onAction2 = profile?.id?.let { id -> { nav.favCharacters(id) } })
                if (shown.isNotEmpty()) dev.viko.listaanimes.ui.components.FavCharacterRow(shown) { nav.character(it) }
                if (edit) FavCharactersDialog(chars, style, onDismiss = { edit = false }) { c.settings.setProfileStyle(it) }
            }
            if (stage >= 2 && favAnime.isNotEmpty()) item(key = "fa") {
                SectionHeader(t("Animes favoritos"), favAnime.size)
                PosterRow(favAnime, "fa", filter = false) { m, k -> nav.detail(m.id, k) }
            }
            if (stage >= 2 && favManga.isNotEmpty()) item(key = "fm") {
                SectionHeader(t("Mangás favoritos"), favManga.size)
                PosterRow(favManga, "fm", filter = false) { m, k -> nav.detail(m.id, k) }
            }
            if (stage >= 2) item(key = "links") {
                Column(Modifier.padding(top = 12.dp).enterAnimation(2)) {
                    profile?.let { pr ->
                        LinkRow(t("Meu perfil público"), icon = androidx.compose.material.icons.Icons.Outlined.AccountCircle) { nav.profile(pr.id) }
                    }
                    // Listas numa linha, como reviews e histórico: abre o gerenciador com Anime, Mangá e Curadoria.
                    var listsOpen by remember { androidx.compose.runtime.mutableStateOf(false) }
                    val curationNow by c.curation.curation.collectAsStateWithLifecycle(null)
                    val listCount = profile?.animeCustomLists.orEmpty().size + profile?.mangaCustomLists.orEmpty().size + curationNow?.lists.orEmpty().size
                    LinkRow(
                        t("Minhas listas"), sub = if (listCount > 0) t("{0} listas", listCount) else null,
                        icon = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.List,
                    ) { listsOpen = true }
                    if (listsOpen) dev.viko.listaanimes.ui.components.CustomListsManager(
                        MediaKind.ANIME, switchKind = true, onOpenCurated = { id -> nav.curated(id) }, onDismiss = { listsOpen = false },
                    )
                    LinkRow(t("Minhas reviews"), icon = androidx.compose.material.icons.Icons.Outlined.RateReview) { nav.myReviews() }
                    LinkRow(t("Histórico"), icon = androidx.compose.material.icons.Icons.Outlined.History) { nav.history() }
                    LinkRow(t("Notificações"), icon = androidx.compose.material.icons.Icons.Outlined.Notifications) { nav.notifications() }
                    LinkRow(t("Configurações"), icon = androidx.compose.material.icons.Icons.Outlined.Settings) { nav.settings() }
                    // Easter egg: às vezes a Mimi espia no canto do perfil.
                    dev.viko.listaanimes.ui.components.MimiEgg(
                        dev.viko.listaanimes.ui.components.MimiPose.PEEK_SIDE, screenKey = "you",
                        height = 80.dp, modifier = Modifier.align(Alignment.End).padding(end = 12.dp, top = 8.dp),
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String?, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    Row(
        modifier.panel(8.dp).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.Icon(icon, null, tint = p.accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            if (value == null) Dash() else Text(value, style = Mono.style(17, FontWeight.SemiBold))
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.textSecondary, maxLines = 1)
        }
    }
}

@Composable private fun Dash() = Text("–", style = Mono.style(14), color = AppTheme.palette.textTertiary)
@Composable private fun Num(v: String?) = if (v == null) Dash() else Text(v, style = Mono.style(14, FontWeight.Medium))

@Composable
private fun StatRow(label: String, value: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.weight(1f))
        value()
    }
}

// ---------------- Histórico ----------------

class HistoryViewModel(c: AppContainer) : ViewModel() {
    val entries = c.lists.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun HistoryScreen(nav: Nav) {
    var tab by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Histórico"), onBack = nav::back)
        dev.viko.listaanimes.ui.components.Segmented(listOf(t("Episódios"), t("Concluídos")), tab, { tab = it }, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (tab == 0) EpisodeHistory(nav) else CompletedHistory(nav)
    }
}

/** Obras concluídas por mês e as notas especiais. */
@Composable
private fun CompletedHistory(nav: Nav) {
    val vm = appViewModel { HistoryViewModel(it) }
    val entries by vm.entries.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    val p = AppTheme.palette
    val pt = dev.viko.listaanimes.i18n.I18n.locale
    Column(Modifier.fillMaxSize()) {
        val all = entries ?: return@Column
        // Tudo acima de A++ (95–100), com ou sem nota especial guardada.
        val specials = all.filter { e -> e.entry.scoreRaw >= 95 && e.media != null }
            .sortedByDescending { Scores.sortKey(it.entry.scoreRaw, it.special?.position) }
        val completed = all.filter { it.entry.status == ListStatus.COMPLETED && it.media != null }
        val byMonth = completed.groupBy { e -> e.entry.completedAt.let { d -> if (d.year != null && d.month != null) YearMonth.of(d.year, d.month) else null } }
        val months = byMonth.keys.filterNotNull().sortedDescending()
        LazyColumn(Modifier.fillMaxSize()) {
            if (specials.isNotEmpty()) {
                item { SectionHeader(t("Notas especiais"), specials.size) }
                items(specials, key = { "sp-${it.entry.mediaId}" }) { HistoryRow(it) { nav.detail(it.entry.mediaId) } }
            }
            if (months.isEmpty() && specials.isEmpty()) item { EmptyState(t("Nada completo ainda.")) }
            months.forEach { ym ->
                val rows = byMonth[ym].orEmpty().sortedByDescending { it.entry.completedAt.toLocalDate() }
                val eps = rows.filter { it.entry.kind == MediaKind.ANIME }.sumOf { it.entry.progress }
                val chs = rows.filter { it.entry.kind == MediaKind.MANGA }.sumOf { it.entry.progress }
                item(key = "m-$ym") {
                    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 6.dp)) {
                        Text(ym.format(DateTimeFormatter.ofPattern(t("MMMM 'de' yyyy"), pt)).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall)
                        Text(listOfNotNull(t("{0} obras", rows.size), eps.takeIf { it > 0 }?.let { t("{0} ep.", it) }, chs.takeIf { it > 0 }?.let { t("{0} cap.", it) }).joinToString(" · "),
                            style = Mono.style(12), color = p.textSecondary)
                    }
                }
                items(rows, key = { "c-${it.entry.mediaId}" }) { HistoryRow(it) { nav.detail(it.entry.mediaId) } }
            }
            val undated = byMonth[null].orEmpty()
            if (undated.isNotEmpty()) {
                item { SectionHeader(t("Sem data"), undated.size) }
                items(undated, key = { "u-${it.entry.mediaId}" }) { HistoryRow(it) { nav.detail(it.entry.mediaId) } }
            }
        }
    }
}

@Composable
private fun HistoryRow(row: EntryWithMedia, onClick: () -> Unit) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val m = row.media!!
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Cover(m.coverMedium ?: m.coverLarge, 34.dp, placeholder = m.coverColor, adult = m.isAdult)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(row.entry.completedAt.format().ifEmpty { "–" }, style = Mono.style(12), color = p.textTertiary)
        }
        if (row.entry.scoreRaw > 0) ScoreView(row.entry.scoreRaw, row.special?.position, s.primaryScore, null, ScoreSize.Small)
    }
}

// ---------------- Notificações ----------------

class NotificationsViewModel(private val c: AppContainer) : ViewModel() {
    val list = c.notifications.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val seenBefore = MutableStateFlow(Long.MAX_VALUE)
    val error = MutableStateFlow<String?>(null)
    val loading = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            seenBefore.value = c.notifications.seenAt.first()
            refresh()
        }
    }

    fun refresh() = viewModelScope.launch {
        loading.value = true
        try { c.notifications.refresh(markRead = true); error.value = null } catch (e: Exception) { error.value = e.toUserMessage() } finally { loading.value = false }
    }
}

@Composable
fun NotificationsScreen(nav: Nav) {
    val vm = appViewModel { NotificationsViewModel(it) }
    val list by vm.list.collectAsStateWithLifecycle()
    val seen by vm.seenBefore.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    var filter by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(dev.viko.listaanimes.data.repo.NotificationGroup.ALL) }
    val items = androidx.compose.runtime.remember(list, seen, filter) { dev.viko.listaanimes.data.repo.NotificationRules.items(list, filter, seen) }
    val counts = androidx.compose.runtime.remember(list, seen) { dev.viko.listaanimes.data.repo.NotificationRules.unreadCounts(list, seen) }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Notificações"), onBack = nav::back)
        error?.let { MessageBar(it) }
        NotificationFilters(filter, counts, present = androidx.compose.runtime.remember(list) { list.map { dev.viko.listaanimes.data.repo.NotificationRules.group(it) }.toSet() }) { filter = it }
        dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = loading, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize()) {
                if (items.isEmpty() && !loading) item { EmptyState(t("Nenhuma notificação.")) }
                items(items, key = { it.main.id }) { item ->
                    val n = item.main
                    NotificationRow(item) {
                        when {
                            n.media != null -> nav.detail(n.media.id)
                            n.type == "ACTIVITY_MESSAGE" && n.user != null -> nav.chat(n.user)
                            n.activityId != null -> nav.activity(n.activityId)
                            n.threadId != null -> nav.thread(n.threadId)
                            n.user != null -> nav.profile(n.user.id)
                        }
                    }
                }
            }
        }
    }
}

/** Chips por tipo; só aparecem os tipos que existem na lista, com a contagem de não lidas. */
@Composable
private fun NotificationFilters(
    selected: dev.viko.listaanimes.data.repo.NotificationGroup,
    counts: Map<dev.viko.listaanimes.data.repo.NotificationGroup, Int>,
    present: Set<dev.viko.listaanimes.data.repo.NotificationGroup>,
    onSelect: (dev.viko.listaanimes.data.repo.NotificationGroup) -> Unit,
) {
    val all = listOf(
        dev.viko.listaanimes.data.repo.NotificationGroup.ALL to t("Todas"), dev.viko.listaanimes.data.repo.NotificationGroup.EPISODES to t("Episódios"), dev.viko.listaanimes.data.repo.NotificationGroup.REACTIONS to t("Curtidas"), dev.viko.listaanimes.data.repo.NotificationGroup.REPLIES to t("Respostas"),
        dev.viko.listaanimes.data.repo.NotificationGroup.FOLLOWS to t("Seguidores"), dev.viko.listaanimes.data.repo.NotificationGroup.FORUM to t("Fórum"), dev.viko.listaanimes.data.repo.NotificationGroup.UPDATES to t("Obras"),
    ).filter { (g, _) -> g == dev.viko.listaanimes.data.repo.NotificationGroup.ALL || g in present }
    androidx.compose.foundation.lazy.LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
    ) {
        items(all, key = { it.first.name }) { (g, label) ->
            val n = counts[g] ?: 0
            dev.viko.listaanimes.ui.components.Pill(if (n > 0) "$label · $n" else label, selected = g == selected, onClick = { onSelect(g) })
        }
    }
}

@Composable
private fun NotificationRow(item: dev.viko.listaanimes.data.repo.NotificationItem, onClick: () -> Unit) {
    val n = item.main
    val s = LocalSettings.current
    val p = AppTheme.palette
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 6.dp, end = 20.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Box(Modifier.width(14.dp), contentAlignment = Alignment.Center) { if (item.unread) NewDot() }
        if (n.kind == "SOCIAL") StackedAvatars(item.users.ifEmpty { listOfNotNull(n.user) })
        else Cover(n.media?.coverMedium, 36.dp, placeholder = n.media?.coverColor, adult = n.media?.isAdult == true)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            n.media?.let { Text(it.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            Text(n.text, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            if (item.users.size > 1) Text(t("e mais {0}", item.users.size - 1), style = MaterialTheme.typography.labelSmall, color = p.accent)
        }
        Text(ago(n.createdAt), style = Mono.style(12), color = p.textTertiary)
    }
}

/** Até 3 avatares sobrepostos (curtidas juntadas). */
@Composable
private fun StackedAvatars(users: List<dev.viko.listaanimes.data.repo.UserRef>) {
    val shown = users.take(3)
    val p = AppTheme.palette
    androidx.compose.foundation.layout.Box(Modifier.width(36.dp + 12.dp * (shown.size - 1).coerceAtLeast(0)).height(36.dp)) {
        shown.asReversed().forEachIndexed { i, u ->
            val idx = shown.size - 1 - i
            androidx.compose.foundation.layout.Box(
                Modifier.padding(start = (12 * idx).dp).size(36.dp).clip(androidx.compose.foundation.shape.CircleShape)
                    .background(p.background).padding(1.5.dp),
            ) { dev.viko.listaanimes.ui.components.Avatar(u.avatar, 33.dp) }
        }
    }
}

fun ago(epoch: Long): String {
    val d = nowEpoch() - epoch
    return when {
        d < 3600 -> t("{0} min", (d / 60).coerceAtLeast(1))
        d < 86400 -> "${d / 3600} h"
        d < 30 * 86400 -> "${d / 86400} d"
        else -> t("{0} mês", d / (30 * 86400))
    }
}

/** Bio do AniList: lida em markdown; dá para editar quando há login. */
@Composable
private fun BioCard(profile: Profile?) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val p = AppTheme.palette
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var editing by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var saving by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var error by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val about = profile?.about.orEmpty()
    val canEdit = c.auth.token() != null && profile != null
    if (about.isBlank() && !canEdit) return
    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().panel(8.dp).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("Sobre mim"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (canEdit) androidx.compose.material3.IconButton(onClick = { editing = true }, modifier = Modifier.size(32.dp)) {
                androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Outlined.Edit, t("Editar"), tint = p.accent, modifier = Modifier.size(18.dp))
            }
        }
        if (about.isBlank()) Text(t("Sem bio."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        else {
            androidx.compose.foundation.layout.Box(Modifier.then(if (!expanded) Modifier.heightIn(max = 160.dp).clipToBounds() else Modifier)) {
                dev.viko.listaanimes.ui.components.MarkdownView(about)
            }
            if (about.length > 300) Text(
                if (expanded) t("Mostrar menos") else t("Ler tudo"), style = MaterialTheme.typography.labelLarge, color = p.accent,
                modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(8.dp)).clickable { expanded = !expanded }.padding(vertical = 4.dp),
            )
        }
        error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
    }
    if (editing && profile != null) {
        var text by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(about) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!saving) editing = false },
            title = { Text(t("Sobre mim")) },
            text = {
                androidx.compose.material3.OutlinedTextField(text, { text = it }, minLines = 6, maxLines = 12, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(t("Markdown, img(url), @usuário…")) })
            },
            confirmButton = {
                androidx.compose.material3.TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            c.social.setAbout(text)
                            c.db.cache().put(dev.viko.listaanimes.data.db.CacheBlob("profile",
                                kotlinx.serialization.json.Json.encodeToString(Profile.serializer(), profile.copy(about = text)), System.currentTimeMillis() / 1000))
                            error = null; editing = false
                        } catch (e: Exception) { error = e.toUserMessage(t("Não foi possível salvar a bio.")) } finally { saving = false }
                    }
                }) { Text(if (saving) t("Salvando…") else t("Salvar")) }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { editing = false }) { Text(t("Cancelar")) } },
        )
    }
}

/**
 * Escolher se a seção aparece e quais personagens mostrar, em tela cheia: uma grade de fotos grandes;
 * tocar esconde ou mostra. Os escondidos ficam apagados, com um olho cortado.
 */
@Composable
private fun FavCharactersDialog(
    chars: List<dev.viko.listaanimes.data.repo.FavCharacter>,
    style: dev.viko.listaanimes.data.settings.ProfileStyle,
    onDismiss: () -> Unit,
    onSave: suspend (dev.viko.listaanimes.data.settings.ProfileStyle) -> Unit,
) {
    val p = AppTheme.palette
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var show by remember { androidx.compose.runtime.mutableStateOf(style.showFavCharacters) }
    var hidden by remember { androidx.compose.runtime.mutableStateOf(style.hiddenCharacters) }
    val changed = show != style.showFavCharacters || hidden != style.hiddenCharacters
    val visible = chars.count { it.id !in hidden }
    val ctxS = androidx.compose.ui.platform.LocalContext.current
    val still = remember { dev.viko.listaanimes.ui.components.reducedMotion(ctxS) }
    dev.viko.listaanimes.ui.components.FullScreenPanel(
        t("Personagens favoritos"),
        onBack = onDismiss,
        bottom = {
            dev.viko.listaanimes.ui.components.PanelButton(t("Salvar"), enabled = changed) {
                scope.launch { onSave(style.copy(showFavCharacters = show, hiddenCharacters = hidden)) }
                onDismiss()
            }
        },
    ) {
        Row(Modifier.fillMaxWidth().clickable { show = !show }.padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Mostrar no perfil"), style = MaterialTheme.typography.bodyLarge)
                Text(
                    if (show) t("{0} de {1} aparecem. Toque numa foto para esconder ou mostrar.", visible, chars.size) else t("A seção fica escondida no seu perfil."),
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                )
            }
            androidx.compose.material3.Switch(show, { show = it })
        }
        if (show) Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            dev.viko.listaanimes.ui.components.Pill(t("Mostrar todos"), hidden.isEmpty(), { hidden = emptySet() })
            Spacer(Modifier.width(8.dp))
            dev.viko.listaanimes.ui.components.Pill(t("Esconder todos"), visible == 0, { hidden = chars.map { it.id }.toSet() })
        }
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Adaptive(104.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (show) 1f else 0.4f },
        ) {
            items(chars.size, key = { chars[it].id }) { i ->
                val ch = chars[i]
                val on = ch.id !in hidden
                val shape = RoundedCornerShape(8.dp)
                // #147: ao marcar, a foto dá um pulinho e o check aparece; ao desmarcar, o contrário. Menos movimento = troca direta.
                val dur = if (still) 0 else 220
                val fade by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0.35f, androidx.compose.animation.core.tween(dur), label = "fc-alpha")
                val border by androidx.compose.animation.animateColorAsState(if (on) p.accent else androidx.compose.ui.graphics.Color.Transparent, androidx.compose.animation.core.tween(dur), label = "fc-border")
                val bump = remember { androidx.compose.animation.core.Animatable(1f) }
                var first by remember { androidx.compose.runtime.mutableStateOf(true) }
                androidx.compose.runtime.LaunchedEffect(on) {
                    if (first) { first = false; return@LaunchedEffect }
                    if (!still) { bump.animateTo(if (on) 1.06f else 0.94f, androidx.compose.animation.core.tween(110)); bump.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.5f)) }
                }
                Box(
                    Modifier.then(if (still) Modifier else Modifier.animateItem()).fillMaxWidth().aspectRatio(0.72f)
                        .graphicsLayer { scaleX = bump.value; scaleY = bump.value }
                        .clip(shape).background(p.surfaceAlt)
                        .border(2.dp, border, shape)
                        .clickable(enabled = show) { hidden = if (on) hidden + ch.id else hidden - ch.id },
                ) {
                    AsyncImage(ch.image, ch.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().graphicsLayer { alpha = fade })
                    Box(
                        Modifier.fillMaxWidth().align(Alignment.BottomCenter)
                            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.Transparent, androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.75f))))
                            .padding(start = 8.dp, end = 8.dp, top = 18.dp, bottom = 6.dp),
                    ) {
                        Text(ch.name, color = androidx.compose.ui.graphics.Color.White, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(6.dp).size(26.dp).clip(RoundedCornerShape(13.dp))
                            .background(if (on) p.accent else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.animation.Crossfade(on, animationSpec = androidx.compose.animation.core.tween(dur), label = "fc-check") { on ->
                        androidx.compose.material3.Icon(
                            if (on) androidx.compose.material.icons.Icons.Filled.Check else androidx.compose.material.icons.Icons.Outlined.VisibilityOff,
                            if (on) t("Aparece") else t("Escondido"),
                            tint = if (on) MaterialTheme.colorScheme.onPrimary else androidx.compose.ui.graphics.Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        }
                    }
                }
            }
        }
    }
}

/** Suas conquistas numa tela própria (o troféu do topo do Você): mapa do último ano e os níveis. */
@Composable
fun AchievementsScreen(nav: Nav) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val profile by androidx.compose.runtime.remember { c.media.observeCache("profile", Profile.serializer()) }.collectAsStateWithLifecycle(null)
    val selos by c.selos.selos.collectAsStateWithLifecycle(initialValue = dev.viko.listaanimes.domain.Selos.EMPTY)
    var followers by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val pr = profile
    androidx.compose.runtime.LaunchedEffect(pr?.id) {
        pr?.id?.let { id -> runCatching { followers = c.social.followCounts(id).first } }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Conquistas"), onBack = nav::back)
        if (pr == null) { dev.viko.listaanimes.ui.components.SkeletonRows(4); return@Column }
        Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(bottom = 24.dp)) {
            dev.viko.listaanimes.ui.components.ProfileAchievements(pr.id, mine = true, followers = followers, selos = selos.of(pr.name))
        }
    }
}

/** Atalho para a Retrospectiva do ano (em Você e nas Estatísticas da própria conta). */
@Composable
fun RecapEntry(nav: Nav, modifier: Modifier = Modifier) {
    if (!remember { dev.viko.listaanimes.domain.recap.RecapPeriod.inSeason(java.time.LocalDate.now()) }) return
    val year = remember { dev.viko.listaanimes.domain.recap.RecapPeriod.defaultYear(java.time.LocalDate.now()) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val still = remember { dev.viko.listaanimes.ui.components.reducedMotion(ctx) }
    // Cartão vivo: fundo preto com manchas de cor que nadam pelo cartão o tempo todo. Parado com menos movimento.
    val clock = androidx.compose.animation.core.rememberInfiniteTransition(label = "recap-card")
    val t = clock.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(5200, easing = androidx.compose.animation.core.LinearEasing)),
        label = "recap-card-t",
    )
    val pop = androidx.compose.ui.graphics.Color(0xFFFFC85A)
    val colors = listOf(
        androidx.compose.ui.graphics.Color(0xFF8A3FFC), androidx.compose.ui.graphics.Color(0xFFE0245E),
        androidx.compose.ui.graphics.Color(0xFF1D7BFF), pop,
    )
    Box(
        modifier.fillMaxWidth().height(104.dp).clip(RoundedCornerShape(8.dp))
            .drawBehind {
                val tt = if (still) 0.8f else t.value
                drawRect(androidx.compose.ui.graphics.Color(0xFF07060B))
                val w = size.width; val h = size.height
                fun blob(col: androidx.compose.ui.graphics.Color, r: Float, x: Float, y: Float) = drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to col, 0.5f to col.copy(alpha = col.alpha * 0.4f), 1f to col.copy(alpha = 0f),
                        center = androidx.compose.ui.geometry.Offset(x, y), radius = r,
                    ), r, androidx.compose.ui.geometry.Offset(x, y),
                )
                // Cada cor anda numa curva própria (frequências diferentes), cruzando o cartão de ponta a ponta.
                blob(colors[0].copy(alpha = 0.75f), h * 1.1f, w * (0.5f + 0.42f * kotlin.math.sin(tt)), h * (0.5f + 0.45f * kotlin.math.cos(tt * 2)))
                blob(colors[1].copy(alpha = 0.65f), h * 0.95f, w * (0.5f + 0.45f * kotlin.math.cos(tt + 1.4f)), h * (0.5f + 0.5f * kotlin.math.sin(tt * 3 + 0.5f)))
                blob(colors[2].copy(alpha = 0.6f), h * 0.9f, w * (0.5f - 0.4f * kotlin.math.sin(tt * 2 + 2.2f)), h * (0.5f + 0.4f * kotlin.math.cos(tt + 3f)))
                blob(colors[3].copy(alpha = 0.45f), h * 0.6f, w * (0.5f + 0.35f * kotlin.math.sin(tt * 3 + 4f)), h * (0.5f + 0.35f * kotlin.math.sin(tt * 2)))
                // Véu preto à esquerda, para o texto ficar sempre legível.
                drawRect(androidx.compose.ui.graphics.Brush.horizontalGradient(0f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f), 0.55f to androidx.compose.ui.graphics.Color.Transparent))
            }
            .clickable { nav.recap(year) }.padding(horizontal = 18.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text("$year", style = MaterialTheme.typography.headlineMedium.copy(fontFamily = dev.viko.listaanimes.ui.components.Wordmark, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold), color = pop)
            Text(t("Sua retrospectiva"), style = MaterialTheme.typography.titleMedium, color = androidx.compose.ui.graphics.Color.White)
        }
        androidx.compose.material3.Icon(
            androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}
