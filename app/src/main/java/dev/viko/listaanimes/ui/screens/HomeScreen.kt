package dev.viko.listaanimes.ui.screens

import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.selection.selectable
import dev.viko.listaanimes.ui.components.glow
import dev.viko.listaanimes.ui.components.panel
import androidx.compose.material.icons.automirrored.filled.List
import dev.viko.listaanimes.ui.components.pressable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import dev.viko.listaanimes.ui.theme.AppTheme
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import dev.viko.listaanimes.i18n.t
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import dev.viko.listaanimes.ui.components.enterAnimation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.auth.SessionState
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.ProgressRules
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.EntryRow
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.NewDot
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.nowEpoch
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.nav.startLogin
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val c: AppContainer) : ViewModel() {
    val kind = MutableStateFlow(MediaKind.ANIME)
    val anime = c.lists.observe(MediaKind.ANIME).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val manga = c.lists.observe(MediaKind.MANGA).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val refreshing = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val session = c.auth.state
    val pending = c.lists.pendingCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val hasUnread = combine(c.notifications.observe(), c.notifications.seenAt) { list, seen -> list.any { it.createdAt > seen } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            val last = c.settings.lastSync.first()
            val empty = c.db.entries().count() == 0
            if (c.auth.state.value == SessionState.LOGGED_IN && (empty || nowEpoch() - last > 15 * 60)) refresh(minIntervalSec = 60)
        }
    }

    fun refresh(minIntervalSec: Long = 0) = viewModelScope.launch {
        if (refreshing.value) return@launch
        refreshing.value = true
        try {
            c.lists.fullSync(minIntervalSec)
            error.value = null
            runCatching { c.notifications.refresh(markRead = false) }
        } catch (e: Exception) {
            error.value = SYNC_ERROR
        } finally {
            refreshing.value = false
        }
    }

    fun increment(id: Int) = viewModelScope.launch { c.lists.increment(id) }
    fun setProgress(id: Int, v: Int) = viewModelScope.launch { c.lists.setProgress(id, v) }
    fun toggleSection(key: String) = viewModelScope.launch { c.settings.toggleCollapsed(key) }
    fun toggleGrid(v: Boolean) = viewModelScope.launch { c.settings.setGridLayout(v) }
    fun setStatus(m: dev.viko.listaanimes.domain.Media, st: ListStatus) = viewModelScope.launch { c.lists.add(m, st) }
}

@Composable
fun HomeScreen(nav: Nav) {
    val vm = appViewModel { HomeViewModel(it) }
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val anime by vm.anime.collectAsStateWithLifecycle()
    val manga by vm.manga.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val unread by vm.hasUnread.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    // Aba Hentai (#152): terceira página só com o 18+ e a aba ligados; as obras adultas saem de Anime e Mangá.
    val hentai = dev.viko.listaanimes.domain.AdultMode.tabOn(s.showAdult, s.hentaiTab)
    val pager = androidx.compose.foundation.pager.rememberPagerState { if (hentai) 3 else 2 }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val kind = MediaKind.entries.getOrElse(pager.currentPage) { MediaKind.ANIME }
    val regular = { l: List<EntryWithMedia>? -> l?.filter { r -> r.media?.let { dev.viko.listaanimes.domain.AdultMode.inRegular(it, s.showAdult, s.hentaiTab) } != false } }
    val adultRows = remember(anime, manga, hentai) { if (!hentai) null else listOfNotNull(anime, manga).takeIf { it.size == 2 }?.flatten()?.filter { it.media?.isAdult == true } }

    Column(Modifier.fillMaxSize()) {
        TopBar(dev.viko.listaanimes.i18n.tc("tab", "Início")) {
            dev.viko.listaanimes.ui.components.StreakFlame()
            if (pager.currentPage < 2) IconButton(onClick = { nav.search(kind) }) { Icon(Icons.Outlined.Search, t("Buscar")) }
            IconButton(onClick = { nav.notifications() }) {
                Box {
                    Icon(Icons.Outlined.Notifications, t("Notificações"))
                    if (unread) NewDot(Modifier.align(Alignment.TopEnd))
                }
            }
            // Exibição da lista do início (as mesmas opções da tela de lista).
            var manageLists by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            Box {
                var menu by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                IconButton(onClick = { menu = true }) { Icon(androidx.compose.material.icons.Icons.Default.MoreVert, t("Mais opções")) }
                androidx.compose.material3.DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val pal = dev.viko.listaanimes.ui.theme.AppTheme.palette
                    val sc = androidx.compose.runtime.rememberCoroutineScope()
                    val lc = dev.viko.listaanimes.ui.nav.LocalContainer.current
                    @androidx.compose.runtime.Composable fun check(on: Boolean) { if (on) Icon(androidx.compose.material.icons.Icons.Default.Check, null, tint = pal.accent) }
                    androidx.compose.material3.DropdownMenuItem(text = { androidx.compose.material3.Text(t("Em grade")) }, trailingIcon = { check(s.gridLayout) }, onClick = { vm.toggleGrid(!s.gridLayout) })
                    androidx.compose.material3.DropdownMenuItem(text = { androidx.compose.material3.Text(t("Cores das capas")) }, trailingIcon = { check(s.coverColors) }, onClick = { sc.launch { lc.settings.setCoverColors(!s.coverColors) } })
                    androidx.compose.material3.DropdownMenuItem(text = { androidx.compose.material3.Text(t("Barra de progresso")) }, trailingIcon = { check(s.progressBar) }, onClick = { sc.launch { lc.settings.setProgressBar(!s.progressBar) } })
                    androidx.compose.material3.HorizontalDivider(color = pal.divider)
                    androidx.compose.material3.DropdownMenuItem(
                        text = { androidx.compose.material3.Text(t("Listas personalizadas")) },
                        leadingIcon = { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null) },
                        onClick = { menu = false; manageLists = true },
                    )
                }
            }
            if (manageLists) {
                dev.viko.listaanimes.ui.components.CustomListsManager(kind, onOpenCurated = { nav.curated(it) }, onDismiss = { manageLists = false })
            }
        }
        androidx.compose.animation.AnimatedVisibility(session == SessionState.EXPIRED || error != null || pending > 0) {
            when {
                session == SessionState.EXPIRED -> MessageBar(t("Sua sessão do AniList expirou. Entre de novo para sincronizar."), t("Entrar")) { startLogin(ctx, c) }
                error != null -> MessageBar(error!!)
                else -> MessageBar(if (pending == 1) t("1 alteração aguardando conexão.") else t("{0} alterações aguardando conexão.", pending))
            }
        }
        dev.viko.listaanimes.ui.components.PagerSegmented(pager, listOfNotNull(t("Anime"), t("Mangá"), t("Hentai").takeIf { hentai }), Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = dev.viko.listaanimes.ui.components.warmPages(pager)) { page ->
                if (page == 2) HomeList(nav, vm, MediaKind.ANIME, adultRows, s, hentaiPage = true)
                else {
                    val k = MediaKind.entries[page]
                    HomeList(nav, vm, k, regular(if (k == MediaKind.ANIME) anime else manga), s)
                }
            }
        }
    }
}

@Composable
private fun HomeList(nav: Nav, vm: HomeViewModel, kind: MediaKind, list: List<EntryWithMedia>?, s: dev.viko.listaanimes.data.settings.Settings, hentaiPage: Boolean = false) {
    // Abas por status, na ordem escolhida nas Configurações (Listas e títulos).
    val tabs = s.homeTabs
    var chosen by androidx.compose.runtime.saveable.rememberSaveable(kind) { androidx.compose.runtime.mutableStateOf<ListStatus?>(null) }
    // Sem escolha (ou se a aba escolhida foi tirada), abre na primeira da ordem.
    val selected = chosen?.takeIf { it in tabs } ?: tabs.first()
    // Agrupar e ordenar só quando a lista muda (não a cada recomposição).
    val groupedMemo = remember(list, tabs) {
        val now = nowEpoch()
        list?.let { l ->
            tabs.associateWith { st ->
                val rows = l.filter { it.entry.status == st && it.media != null }
                if (st == ListStatus.PLANNING) rows.sortedByDescending { it.entry.updatedAt }
                else rows.sortedWith(
                    compareByDescending<EntryWithMedia> { ProgressRules.episodesBehind(it.entry, it.media!!, now) > 0 }
                        .thenByDescending { it.entry.updatedAt },
                )
            }
        }
    }
    val cols = dev.viko.listaanimes.ui.components.gridColumns()
    // Calculado só quando a lista muda, não a cada recomposição (rolar rápido recompõe muito).
    val stalled = remember(list) { list?.let { l -> dev.viko.listaanimes.domain.Stalled.find(l.mapNotNull { r -> r.media?.let { r.entry to it } }, nowEpoch()) }.orEmpty() }
    LazyColumn(Modifier.fillMaxSize()) {
        if (!hentaiPage) item {
            LinkRow(if (kind == MediaKind.ANIME) t("Lista completa de anime") else t("Lista completa de mangá"), list?.size?.toString()) { nav.list(kind) }
            ThinDivider()
        }
        val grouped = groupedMemo
        if (list == null || grouped == null) { item { dev.viko.listaanimes.ui.components.SkeletonRows() }; return@LazyColumn }
        if (stalled.isNotEmpty()) item(key = "stalled") { StalledCard(stalled, kind, onStatus = vm::setStatus, onOpen = { nav.detail(it) }) }
        item(key = "tabs") {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                items(tabs.size) { i ->
                    val st = tabs[i]
                    StatusTab(st, kind, grouped[st].orEmpty().size, st == selected) { chosen = st }
                }
            }
        }
        val items = grouped[selected].orEmpty()
        if (items.isEmpty()) item(key = "empty-$selected") { EmptyState(t("Nada aqui.")) }
        if (s.gridLayout) {
            itemsIndexed(items.chunked(cols), key = { _, it -> "g-${selected.name}-${it.first().entry.mediaId}" }, contentType = { _, _ -> "grid" }) { i, rowItems ->
                Box(Modifier.animateItem().enterAnimation(i)) {
                    dev.viko.listaanimes.ui.components.GridRow(rowItems, cols) { row ->
                        val k = dev.viko.listaanimes.ui.components.coverKey("home", row.entry.mediaId)
                        dev.viko.listaanimes.ui.components.EntryGridCell(
                            row.entry, row.media!!, row.special?.position, k, showPlusOne = true,
                            onClick = { nav.detail(row.entry.mediaId, k) },
                            onIncrement = { vm.increment(row.entry.mediaId) },
                            onSetProgress = { vm.setProgress(row.entry.mediaId, it) },
                        )
                    }
                }
            }
        } else {
            itemsIndexed(items, key = { _, it -> "${selected.name}-${it.entry.mediaId}" }, contentType = { _, _ -> "entry" }) { i, row ->
                val k = dev.viko.listaanimes.ui.components.coverKey("home", row.entry.mediaId)
                Column(Modifier.animateItem().enterAnimation(i)) {
                    EntryRow(
                        entry = row.entry, media = row.media!!, special = row.special?.position,
                        showScore = false, showPlusOne = true, coverKey = k,
                        onClick = { nav.detail(row.entry.mediaId, k) },
                        onIncrement = { vm.increment(row.entry.mediaId) },
                        onSetProgress = { vm.setProgress(row.entry.mediaId, it) },
                    )
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Aba de status: ícone, nome e quantidade em texto; a escolhida fica na cor do status, com um traço. No Vytra é um bloco. */
@Composable
private fun StatusTab(st: ListStatus, kind: MediaKind, count: Int, selected: Boolean, onClick: () -> Unit) {
    val p = dev.viko.listaanimes.ui.theme.AppTheme.palette
    val col = dev.viko.listaanimes.ui.theme.statusColor(st)
    if (p.edge != null) { StatusTile(st, kind, count, selected, col, onClick); return }
    val ink by androidx.compose.animation.animateColorAsState(if (selected) col else p.textSecondary, label = "tabink")
    androidx.compose.foundation.layout.Column(Modifier.width(androidx.compose.foundation.layout.IntrinsicSize.Max).selectable(selected, role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick)) {
        Row(Modifier.padding(start = 4.dp, end = 10.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            dev.viko.listaanimes.ui.components.StatusIcon(st, kind, ink, 18.dp)
            Spacer(Modifier.width(6.dp))
            Text(st.label(kind), style = MaterialTheme.typography.labelLarge, color = ink)
            Spacer(Modifier.width(6.dp))
            Text("$count", style = dev.viko.listaanimes.ui.theme.Mono.style(12), color = if (selected) col else p.textTertiary)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) col else androidx.compose.ui.graphics.Color.Transparent))
    }
}

/** Bloco Metro do Vytra: quantidade grande em cima do nome; o escolhido fica cheio na cor do status. */
@Composable
private fun StatusTile(st: ListStatus, kind: MediaKind, count: Int, selected: Boolean, col: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    val p = dev.viko.listaanimes.ui.theme.AppTheme.palette
    val bg by androidx.compose.animation.animateColorAsState(if (selected) col else p.surfaceAlt, label = "tile")
    // Preto ou branco, o que tiver mais contraste com a cor do status.
    val on = if (col.luminance() > 0.18f) androidx.compose.ui.graphics.Color(0xFF10141C) else androidx.compose.ui.graphics.Color.White
    androidx.compose.foundation.layout.Column(
        Modifier.glow(col, on = selected).panel(8.dp, bg).selectable(selected, role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick)
            .width(108.dp).padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("$count", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Light), color = if (selected) on else p.text, modifier = Modifier.weight(1f))
            dev.viko.listaanimes.ui.components.StatusIcon(st, kind, if (selected) on else col, 18.dp)
        }
        Text(st.label(kind), style = MaterialTheme.typography.labelMedium, color = if (selected) on else p.textSecondary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** "Parados": em andamento sem mexer há um mês. Começa fechado; dá para pausar ou largar dali mesmo. */
@Composable
private fun StalledCard(
    rows: List<Pair<dev.viko.listaanimes.domain.ListEntry, dev.viko.listaanimes.domain.Media>>,
    kind: MediaKind,
    onStatus: (dev.viko.listaanimes.domain.Media, ListStatus) -> Unit,
    onOpen: (Int) -> Unit,
) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    var open by remember { androidx.compose.runtime.mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).panel(8.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(t("Parados há mais de um mês"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text("${rows.size}", style = dev.viko.listaanimes.ui.theme.Mono.style(13), color = p.textSecondary)
            Icon(if (open) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, tint = p.textTertiary)
        }
        if (open) rows.forEach { (e, m) ->
            Row(Modifier.fillMaxWidth().clickable { onOpen(m.id) }.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(t("parado há {0} dias", (nowEpoch() - e.updatedAt) / 86400), style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
                }
                androidx.compose.material3.TextButton(onClick = { onStatus(m, ListStatus.PAUSED) }) { Text(ListStatus.PAUSED.label(kind), color = p.accent) }
                androidx.compose.material3.TextButton(onClick = { onStatus(m, ListStatus.DROPPED) }) { Text(t("Largar"), color = p.textSecondary) }
            }
        }
    }
}
