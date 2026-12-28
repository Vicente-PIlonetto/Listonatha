package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.i18n.t
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import kotlinx.coroutines.launch
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.domain.score.Scores
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.EntryRow
import dev.viko.listaanimes.ui.components.icon
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** [descending]: true = maior/mais novo primeiro, false = crescente (A→Z, mais antigo), null = ordem própria. */
enum class ListSort(val label: String) {
    TITLE(t("Título")), SCORE(t("Nota")), PROGRESS(t("Progresso")), UPDATED(t("Última atualização")), STARTED(t("Data de início")), COMPLETED(t("Data de fim")), RELEASE_NEW(t("Lançamento: mais novos")), RELEASE_OLD(t("Lançamento: mais antigos")), AIRING_TODAY(t("Sai hoje"));

    val descending: Boolean? get() = when (this) {
        TITLE, RELEASE_OLD -> false
        AIRING_TODAY -> null
        else -> true
    }
}

data class ListFilter(
    val statuses: Set<ListStatus> = emptySet(),
    val formats: Set<String> = emptySet(),
    val genres: dev.viko.listaanimes.domain.TriFilter = dev.viko.listaanimes.domain.TriFilter(),
    val tags: dev.viko.listaanimes.domain.TriFilter = dev.viko.listaanimes.domain.TriFilter(),
    val year: Int? = null,
    /** Só as adultas ou só as outras: vem das Estatísticas quando a aba separada está ligada. */
    val adult: Boolean? = null,
) {
    val active get() = adult != null || statuses.isNotEmpty() || formats.isNotEmpty() || genres.active || tags.active || year != null

    companion object {
        /** A barra das Estatísticas como filtro ligado, que dá para combinar e tirar. Nota e duração não têm filtro: null. */
        fun from(g: dev.viko.listaanimes.domain.StatsGroup): ListFilter? {
            // Gêneros e tags "mais vistos" não contam o que está planejado.
            val seen = ListStatus.entries.toSet() - ListStatus.PLANNING
            val one = dev.viko.listaanimes.domain.TriFilter(setOf(g.value))
            return when (g.type) {
                dev.viko.listaanimes.domain.StatsGroup.Type.ALL -> ListFilter(adult = g.adult)
                dev.viko.listaanimes.domain.StatsGroup.Type.TAG -> ListFilter(statuses = seen, tags = one, adult = g.adult)
                dev.viko.listaanimes.domain.StatsGroup.Type.GENRE -> ListFilter(statuses = seen, genres = one, adult = g.adult)
                dev.viko.listaanimes.domain.StatsGroup.Type.FORMAT -> ListFilter(formats = setOf(g.value), adult = g.adult)
                dev.viko.listaanimes.domain.StatsGroup.Type.STATUS -> ListStatus.entries.firstOrNull { it.name == g.value }?.let { ListFilter(statuses = setOf(it), adult = g.adult) }
                else -> null
            }
        }
    }
}

object ListLogic {
    fun apply(list: List<EntryWithMedia>, f: ListFilter, query: String, lang: TitleLanguage): List<EntryWithMedia> {
        val q = query.trim().lowercase()
        return list.filter { row ->
            val m = row.media ?: return@filter false
            (f.adult == null || m.isAdult == f.adult) && (f.statuses.isEmpty() || row.entry.status in f.statuses) &&
                (f.formats.isEmpty() || m.format in f.formats) &&
                f.genres.accepts(m.genres) && f.tags.accepts(m.tags) &&
                (f.year == null || (m.seasonYear ?: m.startYear) == f.year) &&
                (q.isEmpty() || listOfNotNull(m.titleRomaji, m.titleEnglish, m.titleNative).plus(m.synonyms).any { it.lowercase().contains(q) })
        }
    }

    fun sort(list: List<EntryWithMedia>, sort: ListSort, lang: TitleLanguage): List<EntryWithMedia> = when (sort) {
        ListSort.TITLE -> list.sortedBy { it.media!!.title(lang).lowercase() }
        // Notas especiais no topo, na ordem exata (SSS+++ acima de tudo).
        ListSort.SCORE -> list.sortedWith(compareByDescending<EntryWithMedia> { Scores.sortKey(it.entry.scoreRaw, it.special?.position) }.thenBy { it.media!!.title(lang) })
        ListSort.PROGRESS -> list.sortedByDescending { it.entry.progress }
        ListSort.AIRING_TODAY -> dev.viko.listaanimes.domain.ListOrdering.airingToday(list, System.currentTimeMillis() / 1000)
        ListSort.UPDATED -> list.sortedByDescending { it.entry.updatedAt }
        ListSort.STARTED -> list.sortedWith(compareByDescending { it.entry.startedAt.toLocalDate() })
        ListSort.COMPLETED -> list.sortedWith(compareByDescending { it.entry.completedAt.toLocalDate() })
        ListSort.RELEASE_NEW -> dev.viko.listaanimes.domain.ListOrdering.byRelease(list, true) { it.media!!.title(lang).lowercase() }
        ListSort.RELEASE_OLD -> dev.viko.listaanimes.domain.ListOrdering.byRelease(list, false) { it.media!!.title(lang).lowercase() }
    }
}

/** Lista de outra pessoa, só para ver: [system] é o formato de nota que ela usa no AniList. */
data class OtherList(val userId: Int, val name: String, val system: dev.viko.listaanimes.domain.score.ScoreSystem?)

class ListViewModel(private val c: AppContainer, val kind: MediaKind, private val other: OtherList? = null, start: ListFilter = ListFilter()) : ViewModel() {
    private val remote = MutableStateFlow<List<EntryWithMedia>?>(null)
    val entries: kotlinx.coroutines.flow.StateFlow<List<EntryWithMedia>?> =
        if (other == null) c.lists.observe(kind).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null) else remote
    val filter = MutableStateFlow(start)
    val sort = MutableStateFlow(ListSort.UPDATED)
    val query = MutableStateFlow("")
    val refreshing = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    // A ordenação escolhida fica salva: fechar e abrir a lista não volta para "Última atualização".
    init {
        if (other != null) loadOther()
        viewModelScope.launch {
            c.settings.listSort(kind)?.let { n -> ListSort.entries.firstOrNull { it.name == n } }?.let { sort.value = it }
        }
    }

    fun setSort(v: ListSort) {
        sort.value = v
        viewModelScope.launch { c.settings.setListSort(kind, v.name) }
    }

    fun refresh() = viewModelScope.launch {
        if (other != null) { loadOther(); return@launch }
        refreshing.value = true
        try { c.lists.fullSync(); error.value = null } catch (e: Exception) { error.value = SYNC_ERROR } finally { refreshing.value = false }
    }

    private fun loadOther() = viewModelScope.launch {
        val o = other ?: return@launch
        refreshing.value = true
        try {
            // 18+ de outras pessoas só aparece com o 18+ ligado e a opção "ver 18+ nas listas de outras pessoas".
            val st = c.settings.current()
            remote.value = c.social.userList(o.userId, kind).filter { it.media?.isAdult != true || (st.showAdult && st.othersAdult) }
            error.value = null
        }
        catch (e: Exception) { error.value = e.toUserMessage(); if (remote.value == null) remote.value = emptyList() }
        finally { refreshing.value = false }
    }

    fun increment(id: Int) = viewModelScope.launch { c.lists.increment(id) }
    fun toggleGrid(v: Boolean) = viewModelScope.launch { c.settings.setGridLayout(v) }
    fun setProgress(id: Int, v: Int) = viewModelScope.launch { c.lists.setProgress(id, v) }

    /** Várias de uma vez (seleção): sem a barra de desfazer, que só cobre uma obra. No escopo do app, para sair da tela no meio não cortar a metade. */
    fun setStatusMany(rows: List<EntryWithMedia>, st: ListStatus) = c.appScope.launch {
        rows.forEach { r -> r.media?.let { c.lists.add(it, st, offer = false) } }
    }
    fun removeMany(ids: Set<Int>) = c.appScope.launch { ids.forEach { c.lists.remove(it) } }
}

@Composable
fun ListScreen(nav: Nav, kind: MediaKind, other: OtherList? = null, group: dev.viko.listaanimes.domain.StatsGroup? = null) {
    if (other == null) { ListContent(nav, kind, null, group); return }
    // Lista de outra pessoa: as notas aparecem no formato dela, sem dar nota nem +1.
    val s = LocalSettings.current
    androidx.compose.runtime.CompositionLocalProvider(
        LocalSettings provides s.copy(primaryScore = other.system ?: s.primaryScore, secondaryScore = null, gridScore = false),
    ) { ListContent(nav, kind, other, group) }
}

@Composable
private fun ListContent(nav: Nav, kind: MediaKind, other: OtherList?, opened: dev.viko.listaanimes.domain.StatsGroup?) {
    val vm = appViewModel(key = "list-$kind-${other?.userId ?: "eu"}-${opened?.encode().orEmpty()}") { ListViewModel(it, kind, other, opened?.let(ListFilter::from) ?: ListFilter()) }
    val listCovers = dev.viko.listaanimes.ui.nav.LocalContainer.current.curation.curation.collectAsStateWithLifecycle(null).value?.customListCovers.orEmpty()
    val entries by vm.entries.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val sort by vm.sort.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    // Grupo aberto pelas Estatísticas; dá para tirar e ver a lista inteira.
    var whole by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val group = opened.takeIf { !whole && it?.let(ListFilter::from) == null }
    var searching by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    var filterSheet by remember { mutableStateOf(false) }
    var manageLists by remember { mutableStateOf(false) }
    // null = fora do modo de seleção.
    var selected by remember { mutableStateOf<Set<Int>?>(null) }
    var confirmRemove by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = selected != null) { selected = null }
    // O que saiu da lista (sync, outra tela) sai da seleção também.
    LaunchedEffect(entries) {
        val ids = entries?.map { it.entry.mediaId }?.toSet() ?: return@LaunchedEffect
        selected = selected?.intersect(ids)
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            when {
                selected != null -> t("{0} selecionadas", selected!!.size)
                other != null && kind == MediaKind.ANIME -> t("Anime de {0}", other.name)
                other != null -> t("Mangá de {0}", other.name)
                kind == MediaKind.ANIME -> t("Anime")
                else -> t("Mangá")
            },
            onBack = { if (selected != null) selected = null else nav.back() },
        ) {
            // Só buscar e filtrar ficam à vista; ordem, grade, seleção e aparência vão para o menu.
            IconButton(onClick = { searching = !searching; if (!searching) vm.query.value = "" }) { Icon(Icons.Outlined.Search, t("Buscar na lista")) }
            IconButton(onClick = { filterSheet = true }) {
                Icon(Icons.Outlined.FilterList, t("Filtros"), tint = if (filter.active) AppTheme.palette.accent else AppTheme.palette.text)
            }
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.Default.MoreVert, t("Mais opções")) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    val pal = AppTheme.palette
                    @Composable fun header(text: String) = Text(
                        text, style = MaterialTheme.typography.labelMedium, color = pal.textTertiary,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 2.dp),
                    )
                    @Composable fun check(on: Boolean) { if (on) Icon(Icons.Filled.Check, null, tint = pal.accent) }
                    header(t("Ordenar por"))
                    // "Sai hoje" só faz sentido para anime (mangá não tem horário de lançamento).
                    ListSort.entries.filter { it != ListSort.AIRING_TODAY || kind == MediaKind.ANIME }.forEach {
                        DropdownMenuItem(
                            text = { Text(it.label) },
                            // Seta mostra o sentido: para baixo = decrescente, para cima = crescente.
                            leadingIcon = { it.descending?.let { d -> Icon(if (d) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward, if (d) t("Decrescente") else t("Crescente"), tint = pal.textSecondary, modifier = Modifier.size(18.dp)) } },
                            trailingIcon = { check(it == sort) },
                            onClick = { vm.setSort(it); sortMenu = false },
                        )
                    }
                    androidx.compose.material3.HorizontalDivider(color = pal.divider)
                    header(t("Exibição"))
                    DropdownMenuItem(
                        text = { Text(t("Em grade")) },
                        trailingIcon = { check(s.gridLayout) },
                        onClick = { vm.toggleGrid(!s.gridLayout) },
                    )
                    val sc = androidx.compose.runtime.rememberCoroutineScope()
                    val lc = dev.viko.listaanimes.ui.nav.LocalContainer.current
                    DropdownMenuItem(text = { Text(t("Cores das capas")) }, trailingIcon = { check(s.coverColors) }, onClick = { sc.launch { lc.settings.setCoverColors(!s.coverColors) } })
                    DropdownMenuItem(text = { Text(t("Barra de progresso")) }, trailingIcon = { check(s.progressBar) }, onClick = { sc.launch { lc.settings.setProgressBar(!s.progressBar) } })
                    if (other == null && selected == null) {
                        androidx.compose.material3.HorizontalDivider(color = pal.divider)
                        DropdownMenuItem(
                            text = { Text(t("Listas personalizadas")) },
                            leadingIcon = { Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.List, null) },
                            onClick = { manageLists = true; sortMenu = false },
                        )
                        DropdownMenuItem(
                            text = { Text(t("Selecionar")) },
                            leadingIcon = { Icon(Icons.Outlined.Checklist, null) },
                            onClick = { selected = emptySet(); sortMenu = false },
                        )
                    }
                }
            }
        }
        if (searching) {
            OutlinedTextField(
                value = query, onValueChange = { vm.query.value = it },
                placeholder = { Text(t("Buscar na lista")) }, singleLine = true,
                trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { vm.query.value = "" }) { Icon(Icons.Default.Close, t("Limpar")) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(4.dp),
            )
        }
        selected?.let { sel ->
            SelectionActions(kind, sel.size, onStatus = { st ->
                vm.setStatusMany(entries.orEmpty().filter { it.entry.mediaId in sel }, st); selected = null
            }, onRemove = { confirmRemove = true })
        }
        if (confirmRemove) androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmRemove = false },
            title = { Text(t("Remover {0} da lista?", selected?.size ?: 0)) },
            text = { Text(t("Não dá para desfazer.")) },
            confirmButton = { TextButton(onClick = { selected?.let(vm::removeMany); selected = null; confirmRemove = false }) { Text(t("Remover")) } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text(t("Cancelar")) } },
        )
        error?.let { MessageBar(it) }
        dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = refreshing, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            val everything = entries ?: return@AppRefreshBox dev.viko.listaanimes.ui.components.SkeletonRows()
            val all = group?.let { g -> everything.filter { r -> r.media?.let { g.matches(r.entry, it) } == true } } ?: everything
            val filtered = ListLogic.sort(ListLogic.apply(all, filter, query, s.titleLanguage), sort, s.titleLanguage)
            val cols = dev.viko.listaanimes.ui.components.gridColumns()
            // #146: entradas, saídas e trocas de lugar animadas (chaves estáveis); com menos movimento, sem animação.
            val ctxA = androidx.compose.ui.platform.LocalContext.current
            val still = remember { dev.viko.listaanimes.ui.components.reducedMotion(ctxA) }
            fun androidx.compose.foundation.lazy.LazyItemScope.anim(): Modifier = if (still) Modifier else Modifier.animateItem()
            LazyColumn(Modifier.fillMaxSize()) {
                group?.let { g ->
                    item(key = "group") {
                        val p = AppTheme.palette
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(statsGroupLabel(g, kind), style = MaterialTheme.typography.titleMedium)
                                Text(t("{0} obras", filtered.size), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                            }
                            TextButton(onClick = { whole = true }) { Text(t("Ver a lista inteira"), color = p.accent) }
                        }
                    }
                }
                if (filter.active) item(key = "filters") { ActiveFilters(filter, kind, filtered.size) { vm.filter.value = it } }
                if (filtered.isEmpty()) item { EmptyState(if (all.isEmpty()) t("Lista vazia.") else t("Nada encontrado com esses filtros.")) }
                s.statusOrder.forEach { st ->
                    val group = filtered.filter { it.entry.status == st }
                    if (group.isEmpty()) return@forEach
                    item(key = "h-$st") {
                        Box(anim()) { dev.viko.listaanimes.ui.components.StatusHeader(st, kind, group.size,
                            onToggle = selected?.let { sel -> { selected = dev.viko.listaanimes.domain.Selection.toggleAll(sel, group.map { it.entry.mediaId }) } }) }
                    }
                    val plus = (st == ListStatus.CURRENT || st == ListStatus.REPEATING) && other == null
                    if (s.gridLayout) {
                        items(group.chunked(cols), key = { "g-${it.first().entry.mediaId}" }) { rowItems ->
                            Box(anim()) { dev.viko.listaanimes.ui.components.GridRow(rowItems, cols) { row ->
                                val k = dev.viko.listaanimes.ui.components.coverKey("list", row.entry.mediaId)
                                Box(Modifier.selectedMark(selected?.contains(row.entry.mediaId) == true)) { dev.viko.listaanimes.ui.components.EntryGridCell(
                                    row.entry, row.media!!, row.special?.position, k, showPlusOne = plus && selected == null,
                                    onClick = { val sel = selected; if (sel != null) selected = dev.viko.listaanimes.domain.Selection.toggle(sel, row.entry.mediaId) else nav.detail(row.entry.mediaId, k) },
                                    onIncrement = { vm.increment(row.entry.mediaId) },
                                    onSetProgress = { vm.setProgress(row.entry.mediaId, it) },
                                ) }
                            } }
                        }
                    } else items(group, key = { it.entry.mediaId }) { row ->
                        val k = dev.viko.listaanimes.ui.components.coverKey("list", row.entry.mediaId)
                        Column(anim().selectedMark(selected?.contains(row.entry.mediaId) == true)) {
                            EntryRow(
                                entry = row.entry, media = row.media!!, special = row.special?.position,
                                showScore = true, showPlusOne = plus && selected == null, coverKey = k,
                                onClick = { val sel = selected; if (sel != null) selected = dev.viko.listaanimes.domain.Selection.toggle(sel, row.entry.mediaId) else nav.detail(row.entry.mediaId, k) },
                                onIncrement = { vm.increment(row.entry.mediaId) },
                                onSetProgress = { vm.setProgress(row.entry.mediaId, it) },
                            )
                        }
                    }
                }
                // Listas personalizadas (só na minha lista): depois das de status, cada uma com as obras marcadas nela.
                if (other == null && group == null) {
                    val customNames = filtered.flatMap { it.entry.customLists.orEmpty() }.distinct().sorted()
                    customNames.forEach { name ->
                        val group = filtered.filter { name in it.entry.customLists.orEmpty() }
                        item(key = "ch-$name") { Box(anim()) { dev.viko.listaanimes.ui.components.CustomListHeader(name, group.size, onClick = { manageLists = true }, cover = listCovers[dev.viko.listaanimes.domain.CurationRules.customListKey(kind, name)]) } }
                        items(group, key = { "c-$name-${it.entry.mediaId}" }) { row ->
                            val k = dev.viko.listaanimes.ui.components.coverKey("list-c", row.entry.mediaId)
                            Box(anim()) { EntryRow(
                                entry = row.entry, media = row.media!!, special = row.special?.position,
                                showScore = true, showPlusOne = false, coverKey = k,
                                onClick = { nav.detail(row.entry.mediaId, k) },
                                onIncrement = { vm.increment(row.entry.mediaId) },
                                onSetProgress = { vm.setProgress(row.entry.mediaId, it) },
                            ) }
                        }
                    }
                }
            }
        }
    }

    if (manageLists) {
        val counts = entries.orEmpty().flatMap { it.entry.customLists.orEmpty() }.groupingBy { it }.eachCount()
        dev.viko.listaanimes.ui.components.CustomListsManager(kind, counts, onOpenCurated = { nav.curated(it) }, onDismiss = { manageLists = false })
    }

    if (filterSheet) {
        val all = entries.orEmpty()
        ModalBottomSheet(
            onDismissRequest = { filterSheet = false },
            containerColor = AppTheme.palette.background,
            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            dragHandle = null,
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp)) {
                FilterGroup(t("Status"), s.statusOrder.map { it to it.label(kind) }, filter.statuses, icon = { it.icon(kind) }) { st ->
                    vm.filter.value = filter.copy(statuses = filter.statuses.toggle(st))
                }
                val formats = all.mapNotNull { it.media?.format }.distinct().sorted()
                FilterGroup(t("Formato"), formats.map { it to Labels.format(it) }, filter.formats) { f ->
                    vm.filter.value = filter.copy(formats = filter.formats.toggle(f))
                }
                fun counted(values: (EntryWithMedia) -> List<String>) = all.flatMap(values).groupingBy { it }.eachCount().entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key }).map { it.key to it.value }
                val genres = remember(all) { counted { it.media?.genres.orEmpty() } }
                val tags = remember(all) { counted { it.media?.tags.orEmpty() } }
                dev.viko.listaanimes.ui.components.TriFilterGroup(t("Gêneros"), genres, filter.genres, { vm.filter.value = filter.copy(genres = it) })
                dev.viko.listaanimes.ui.components.TriFilterGroup(t("Tags"), tags, filter.tags, { vm.filter.value = filter.copy(tags = it) }, search = t("Procurar tag"), limit = 18)
                val years = all.mapNotNull { it.media?.seasonYear ?: it.media?.startYear }.distinct().sortedDescending()
                FilterGroup(t("Ano"), years.map { it to it.toString() }, setOfNotNull(filter.year)) { y ->
                    vm.filter.value = filter.copy(year = if (filter.year == y) null else y)
                }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { vm.filter.value = ListFilter() }) { Text(t("Limpar filtros"), color = AppTheme.palette.textSecondary) }
            }
        }
    }
}

/** O que está filtrando a lista, à vista: tocar tira. */
@Composable
private fun ActiveFilters(f: ListFilter, kind: MediaKind, count: Int, onChange: (ListFilter) -> Unit) {
    val hidden = ListStatus.entries.filter { it !in f.statuses }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            @Composable fun chip(label: String, next: ListFilter) = Pill(label, true, { onChange(next) }, icon = Icons.Default.Close)
            f.tags.include.forEach { chip(it, f.copy(tags = f.tags.copy(include = f.tags.include - it))) }
            f.tags.exclude.forEach { chip(t("sem {0}", it), f.copy(tags = f.tags.copy(exclude = f.tags.exclude - it))) }
            f.genres.include.forEach { chip(it, f.copy(genres = f.genres.copy(include = f.genres.include - it))) }
            f.genres.exclude.forEach { chip(t("sem {0}", it), f.copy(genres = f.genres.copy(exclude = f.genres.exclude - it))) }
            f.formats.forEach { chip(Labels.format(it), f.copy(formats = f.formats - it)) }
            // Todos menos um: uma etiqueta só, em vez de uma por status.
            if (f.statuses.isNotEmpty() && hidden.size == 1) chip(t("sem {0}", hidden.first().label(kind)), f.copy(statuses = emptySet()))
            else f.statuses.forEach { chip(it.label(kind), f.copy(statuses = f.statuses - it)) }
            f.year?.let { chip("$it", f.copy(year = null)) }
            f.adult?.let { chip(if (it) t("Hentai") else t("sem {0}", t("Hentai")), f.copy(adult = null)) }
        }
        Text(t("{0} obras", count), style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(top = 6.dp))
    }
}

fun <T> Set<T>.toggle(v: T): Set<T> = if (v in this) this - v else this + v

@Composable
fun <T> FilterGroup(title: String, options: List<Pair<T, String>>, selected: Set<T>, icon: ((T) -> androidx.compose.ui.graphics.vector.ImageVector)? = null, onToggle: (T) -> Unit) {
    if (options.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, label) -> Pill(label, v in selected, { onToggle(v) }, icon = icon?.invoke(v)) }
    }
}

/** Destaque de obra selecionada. */
@Composable
private fun Modifier.selectedMark(on: Boolean): Modifier {
    val p = AppTheme.palette
    return if (on) this.clip(RoundedCornerShape(8.dp)).background(p.accent.copy(alpha = 0.16f)) else this
}

/** Ações da seleção: mudar o status de todas ou remover. */
@Composable
private fun SelectionActions(kind: MediaKind, count: Int, onStatus: (ListStatus) -> Unit, onRemove: () -> Unit) {
    val p = AppTheme.palette
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Box {
            TextButton(enabled = count > 0, onClick = { menu = true }) { Text(t("Mudar status"), color = if (count > 0) p.accent else p.textTertiary) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                ListStatus.displayOrder.forEach { st ->
                    DropdownMenuItem(text = { Text(st.label(kind)) }, onClick = { menu = false; onStatus(st) })
                }
            }
        }
        TextButton(enabled = count > 0, onClick = onRemove) { Text(t("Remover"), color = if (count > 0) p.textSecondary else p.textTertiary) }
    }
}
