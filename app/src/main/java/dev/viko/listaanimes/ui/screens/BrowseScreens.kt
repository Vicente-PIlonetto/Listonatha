package dev.viko.listaanimes.ui.screens

import androidx.compose.material.icons.outlined.Casino
import androidx.compose.ui.graphics.graphicsLayer
import dev.viko.listaanimes.i18n.t
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.BrowseParams
import dev.viko.listaanimes.data.repo.PersonHit
import dev.viko.listaanimes.data.repo.SearchKind
import dev.viko.listaanimes.data.repo.SeasonRef
import dev.viko.listaanimes.data.repo.TagInfo
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalListStatus
import dev.viko.listaanimes.ui.components.MediaListRow
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Lista paginada para qualquer combinação de filtros. */
class PagedBrowseViewModel(private val c: AppContainer, private val limit: Int? = null) : ViewModel() {
    val items = MutableStateFlow<List<Media>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val done = MutableStateFlow(false)
    var params: BrowseParams? = null; private set
    private var page = 0
    private var job: Job? = null

    fun load(p: BrowseParams, debounceMs: Long = 0) {
        if (p == params && items.value.isNotEmpty()) return
        params = p
        page = 0
        items.value = emptyList()
        done.value = false
        job?.cancel()
        job = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            nextPageInternal()
        }
    }

    fun nextPage() {
        if (loading.value || done.value || params == null) return
        job = viewModelScope.launch { nextPageInternal() }
    }

    private suspend fun nextPageInternal() {
        val p = params ?: return
        loading.value = true
        try {
            val r = c.media.browse(p, page + 1)
            page++
            val merged = (items.value + r.items).distinctBy { it.id }
            items.value = if (limit != null) merged.take(limit) else merged
            done.value = !r.hasNext || (limit != null && items.value.size >= limit)
            error.value = null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error.value = e.toUserMessage()
        } finally { loading.value = false }
    }
}

@Composable
private fun PagedList(vm: PagedBrowseViewModel, nav: Nav, hideOnList: Boolean = false, header: @Composable () -> Unit = {}) {
    val grid = dev.viko.listaanimes.ui.components.LocalSettings.current.gridLayout
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val onList = LocalListStatus.current
    val state = rememberLazyListState()
    EndReached(state) { vm.nextPage() }
    val shown = if (hideOnList) items.filter { it.id !in onList } else items
    val cols = dev.viko.listaanimes.ui.components.gridColumns()
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        item { header() }
        item { RateLimitNotice() }
        error?.let { item { MessageBar(it) } }
        if (grid) {
            items(shown.chunked(cols), key = { "g-${it.first().id}" }) { row ->
                dev.viko.listaanimes.ui.components.GridRow(row, cols) { m ->
                    val k = dev.viko.listaanimes.ui.components.coverKey("b", m.id)
                    dev.viko.listaanimes.ui.components.PosterGridCell(m, k) { nav.detail(m.id, k) }
                }
            }
        } else items(shown, key = { it.id }) { m ->
            val k = dev.viko.listaanimes.ui.components.coverKey("b", m.id)
            Column(Modifier.animateItem()) { MediaListRow(m, k) { nav.detail(m.id, k) } }
        }
        if (!loading && shown.isEmpty() && error == null && vm.params != null) item { EmptyState(t("Nada encontrado.")) }
        if (loading) item { dev.viko.listaanimes.ui.components.SkeletonRows(if (shown.isEmpty()) 6 else 2) }
    }
}

@Composable
internal fun EndReached(state: LazyListState, onEnd: () -> Unit) {
    val reached by remember { derivedStateOf { (state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) >= state.layoutInfo.totalItemsCount - 5 } }
    LaunchedEffect(state) { snapshotFlow { reached }.distinctUntilChanged().filter { it }.collect { onEnd() } }
}

private fun presetTitle(preset: String) = when (preset) {
    "trending" -> t("Em alta")
    "recent" -> t("Recém-adicionados")
    "popular" -> t("Mais populares")
    "top" -> t("Top 100")
    else -> t("Obras")
}

private fun presetSort(preset: String) = when (preset) {
    "trending" -> listOf("TRENDING_DESC", "POPULARITY_DESC")
    "recent" -> listOf("ID_DESC")
    "top" -> listOf("SCORE_DESC")
    else -> listOf("POPULARITY_DESC")
}

@Composable
fun BrowseScreen(nav: Nav, preset: String, kind: MediaKind, country: String?, formats: List<String>) {
    // "h-..." = "ver tudo" da aba Hentai do Descobrir: mesma listagem, só com obras adultas.
    val adult = preset.startsWith("h-")
    val base = preset.removePrefix("h-")
    val vm = appViewModel(key = "browse-$preset-$kind-$country-$formats") { PagedBrowseViewModel(it, if (base == "top") 100 else null) }
    LaunchedEffect(Unit) { vm.load(BrowseParams(kind, presetSort(base), country = country, formats = formats, adultOnly = adult)) }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (adult) "${presetTitle(base)} · ${t("Hentai")}" else presetTitle(base), onBack = nav::back) { GridButton() }
        PagedList(vm, nav)
    }
}

private val seasonSorts = listOf(
    "POPULARITY_DESC" to t("Popularidade"), "SCORE_DESC" to t("Nota"), "START_DATE" to t("Estreia"), "TITLE_ROMAJI" to t("Título"),
)

@Composable
fun SeasonScreen(nav: Nav, next: Boolean) {
    val vm = appViewModel(key = "season") { PagedBrowseViewModel(it) }
    var season by remember { mutableStateOf(SeasonRef.current().let { if (next) it.next() else it }) }
    var formats by remember { mutableStateOf(emptyList<String>()) }
    var sort by remember { mutableStateOf("POPULARITY_DESC") }
    var hide by remember { mutableStateOf(false) }
    var sortMenu by remember { mutableStateOf(false) }
    LaunchedEffect(season, formats, sort) {
        vm.load(BrowseParams(MediaKind.ANIME, listOf(sort), season = season, formats = formats))
    }
    val p = AppTheme.palette
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Temporada"), onBack = nav::back) {
            GridButton()
            Box {
                IconButton(onClick = { sortMenu = true }) { Icon(Icons.AutoMirrored.Filled.Sort, t("Ordenar")) }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    seasonSorts.forEach { (k, label) ->
                        DropdownMenuItem(text = { Text(label, color = if (k == sort) p.accent else p.text) }, onClick = { sort = k; sortMenu = false })
                    }
                }
            }
        }
        PagedList(vm, nav, hideOnList = hide) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { season = season.previous() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, t("Temporada anterior")) }
                    Text(season.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    IconButton(onClick = { season = season.next() }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, t("Próxima temporada")) }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Labels.animeFormats.forEach { f ->
                        Pill(Labels.format(f), f in formats, { formats = if (f in formats) formats - f else formats + f })
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Esconder o que está na minha lista"), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = hide, onCheckedChange = { hide = it }, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.background, uncheckedBorderColor = p.divider, uncheckedTrackColor = p.surfaceAlt, uncheckedThumbColor = p.textTertiary))
                }
                ThinDivider()
            }
        }
    }
}

/** Gêneros "de nicho": no AniList são tags. Só aparecem as que existem na lista de tags. */
private val NICHE_TAGS = listOf(
    "Isekai", "Reincarnation", "Iyashikei", "Cute Girls Doing Cute Things", "Shounen", "Seinen", "Shoujo", "Josei",
    "Villainess", "Cultivation", "Time Loop", "Time Manipulation", "Super Power", "Martial Arts", "Survival", "Dungeon",
    "Video Games", "Virtual World", "Idol", "Female Harem", "Male Harem", "Boys' Love", "Yuri", "Love Triangle",
    "Vampire", "Zombie", "Demons", "Gods", "Mythology", "Kaiju", "Super Robot", "Real Robot", "Cyberpunk", "Space",
    "Post-Apocalyptic", "Military", "Samurai", "Ninja", "Pirates", "Historical", "Detective", "Revenge", "Tragedy",
    "Gore", "Body Swapping", "Food", "Magic", "School", "Rural", "Otaku Culture", "Gyaru", "Tsundere", "Anti-Hero",
    "Coming of Age", "Found Family",
)

class GenresViewModel(private val c: AppContainer) : ViewModel() {
    val genres = MutableStateFlow<List<String>>(emptyList())
    val tags = MutableStateFlow<List<TagInfo>>(emptyList())
    val error = MutableStateFlow<String?>(null)
    init {
        viewModelScope.launch {
            try { val gt = c.media.genresTags(); genres.value = gt.genres; tags.value = gt.tags } catch (e: Exception) { error.value = e.toUserMessage() }
        }
    }
}

@Composable
fun GenreTagScreen(nav: Nav, initialKind: MediaKind, initialGenre: String? = null, initialTag: String? = null) {
    val gvm = appViewModel { GenresViewModel(it) }
    val vm = appViewModel(key = "genre-browse-$initialKind-$initialGenre-$initialTag") { PagedBrowseViewModel(it) }
    val genres by gvm.genres.collectAsStateWithLifecycle()
    val tags by gvm.tags.collectAsStateWithLifecycle()
    val error by gvm.error.collectAsStateWithLifecycle()
    var kind by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(initialKind) }
    var selG by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(setOfNotNull(initialGenre)) }
    var selT by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(setOfNotNull(initialTag)) }
    var tagQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var showTags by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(kind, selG, selT) {
        if (selG.isNotEmpty() || selT.isNotEmpty()) vm.load(BrowseParams(kind, listOf("POPULARITY_DESC"), genres = selG.toList(), tags = selT.toList()), 400)
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(initialTag ?: initialGenre ?: t("Filtros"), onBack = nav::back) {
            RandomButton(kind, selG.toList(), selT.toList(), nav)
            GridButton()
        }
        error?.let { MessageBar(it) }
        PagedList(vm, nav) {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Segmented(listOf(t("Anime"), t("Mangá")), kind.ordinal, { kind = MediaKind.entries[it] })
                Text(t("Gêneros"), style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    genres.forEach { g -> Pill(g, g in selG, { selG = selG.toggle(g) }) }
                }
                val known = remember(tags) { tags.map { it.name }.toSet() }
                val niche = NICHE_TAGS.filter { it in known }
                if (niche.isNotEmpty()) {
                    Text(t("Nichos"), style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        niche.forEach { t -> Pill(t, t in selT, { selT = selT.toggle(t) }) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Text(t("Tags"), style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.weight(1f))
                    if (selG.isNotEmpty() || selT.isNotEmpty()) Text(t("limpar"), style = MaterialTheme.typography.labelLarge, color = AppTheme.palette.accent,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { selG = emptySet(); selT = emptySet() }.padding(8.dp))
                    Text(if (showTags) t("ocultar todas") else t("ver todas ({0})", tags.size), style = MaterialTheme.typography.labelLarge, color = AppTheme.palette.accent,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { showTags = !showTags }.padding(8.dp))
                }
                OutlinedTextField(tagQuery, { tagQuery = it; if (it.isNotBlank()) showTags = true }, placeholder = { Text(t("Procurar tag")) }, singleLine = true,
                    leadingIcon = { Icon(androidx.compose.material.icons.Icons.Outlined.Search, null) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), shape = RoundedCornerShape(14.dp))
                if (selT.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    selT.forEach { t -> Pill(t, true, { selT = selT - t }) }
                }
                if (showTags) {
                    val q = tagQuery.trim().lowercase()
                    tags.filter { it.name !in selT && (q.isEmpty() || it.name.lowercase().contains(q)) }.groupBy { it.category ?: t("Outras") }
                        .toSortedMap().forEach { (cat, list) ->
                            Text(cat, style = MaterialTheme.typography.labelSmall, color = AppTheme.palette.textTertiary, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                list.forEach { t -> Pill(t.name, false, { selT = selT + t.name }) }
                            }
                        }
                }
                Spacer(Modifier.height(12.dp))
                ThinDivider()
                if (selG.isEmpty() && selT.isEmpty()) EmptyState(t("Escolha um gênero ou tag."))
            }
        }
    }
}

/** Busca paginada de personagens, staff e estúdios; os resultados valem só para o par (texto, tipo) carregado. */
class PersonSearchViewModel(private val c: AppContainer) : ViewModel() {
    val items = MutableStateFlow<List<PersonHit>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val done = MutableStateFlow(false)
    val key = MutableStateFlow<Pair<String, SearchKind>?>(null)
    private var page = 0
    private var job: Job? = null

    fun load(q: String, kind: SearchKind, debounceMs: Long = 0) {
        val k = q to kind
        if (k == key.value && items.value.isNotEmpty()) return
        key.value = k
        page = 0
        items.value = emptyList()
        done.value = false
        error.value = null
        job?.cancel()
        job = viewModelScope.launch {
            if (debounceMs > 0) delay(debounceMs)
            nextPageInternal(k)
        }
    }

    fun nextPage() {
        val k = key.value ?: return
        if (loading.value || done.value) return
        job = viewModelScope.launch { nextPageInternal(k) }
    }

    private suspend fun nextPageInternal(k: Pair<String, SearchKind>) {
        loading.value = true
        try {
            val r = c.media.searchPeople(k.second, k.first, page + 1)
            if (key.value != k) return
            page++
            items.value = (items.value + r.items).distinctBy { it.id }
            done.value = !r.hasNext
            error.value = null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (key.value == k) error.value = e.toUserMessage()
        } finally { if (key.value == k) loading.value = false }
    }
}

@Composable
private fun PersonList(vm: PersonSearchViewModel, expected: Pair<String, SearchKind>, onClick: (PersonHit) -> Unit) {
    val key by vm.key.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    // Uma rolagem por aba: trocar de Personagens para Staff volta ao topo.
    val state = remember(expected.second) { LazyListState() }
    EndReached(state) { vm.nextPage() }
    val shown = if (key == expected) items else emptyList()
    LazyColumn(Modifier.fillMaxSize(), state = state) {
        item { RateLimitNotice() }
        if (key == expected) error?.let { item { MessageBar(it) } }
        items(shown, key = { it.id }) { h ->
            Row(
                Modifier.fillMaxWidth().clickable { onClick(h) }.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (expected.second != SearchKind.STUDIO) {
                    dev.viko.listaanimes.ui.components.Avatar(h.image, 44.dp)
                    Spacer(Modifier.width(14.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(h.name, style = MaterialTheme.typography.bodyLarge)
                    h.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary) }
                }
            }
        }
        val ready = key == expected
        if (ready && !loading && shown.isEmpty() && error == null) item { EmptyState(t("Nada encontrado.")) }
        if (!ready || loading) item { dev.viko.listaanimes.ui.components.SkeletonRows(if (shown.isEmpty()) 6 else 2) }
    }
}

@Composable
fun SearchScreen(nav: Nav, initialKind: MediaKind) {
    val vm = appViewModel(key = "search") { PagedBrowseViewModel(it) }
    val people = appViewModel(key = "search-people") { PersonSearchViewModel(it) }
    // Sobrevivem a girar a tela.
    var kind by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(if (initialKind == MediaKind.ANIME) SearchKind.ANIME else SearchKind.MANGA) }
    var q by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var filters by remember { mutableStateOf(dev.viko.listaanimes.domain.SearchFilters()) }
    var filterSheet by remember { mutableStateOf(false) }
    val media = kind == SearchKind.ANIME || kind == SearchKind.MANGA
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val container = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val recents by container.settings.recentSearches.collectAsStateWithLifecycle(initialValue = emptyList())
    val filterHistory by container.settings.filterHistory.collectAsStateWithLifecycle(initialValue = emptyList())
    val latestQ by androidx.compose.runtime.rememberUpdatedState(q)
    // O que estava digitado ao sair da tela (ou ao tocar em buscar no teclado) entra no histórico.
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { container.appScope.launch { container.settings.addRecentSearch(latestQ) } }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(q, kind, filters) {
        val text = q.trim()
        when (kind) {
            SearchKind.ANIME, SearchKind.MANGA -> if (filters.canSearch(text)) {
                val search = text.takeIf { it.length >= 2 }
                vm.load(
                    BrowseParams(
                        if (kind == SearchKind.ANIME) MediaKind.ANIME else MediaKind.MANGA, filters.sortKeys(search != null), search = search,
                        formats = filters.formats.toList(), genres = filters.genres.toList(), tags = filters.tags.toList(), hideOnList = filters.hideOnList,
                    ),
                    debounceMs = 450,
                )
            }
            else -> if (text.length >= 2) people.load(text, kind, debounceMs = 450)
        }
    }
    val labels = listOf(
        SearchKind.ANIME to t("Anime"), SearchKind.MANGA to t("Mangá"), SearchKind.CHARACTER to t("Personagens"),
        SearchKind.STAFF to t("Staff"), SearchKind.STUDIO to t("Estúdios"),
    )
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Buscar"), onBack = nav::back) {
            if (media) {
                IconButton(onClick = { filterSheet = true }) {
                    androidx.compose.material3.BadgedBox(badge = {
                        if (filters.activeCount > 0) androidx.compose.material3.Badge(containerColor = AppTheme.palette.accent) { Text("${filters.activeCount}") }
                    }) { Icon(Icons.Outlined.FilterList, t("Filtros"), tint = if (filters.activeCount > 0) AppTheme.palette.accent else AppTheme.palette.text) }
                }
                GridButton()
            }
        }
        OutlinedTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            placeholder = { Text(t("Buscar")) },
            trailingIcon = { if (q.isNotEmpty()) IconButton(onClick = { q = "" }) { Icon(Icons.Default.Close, t("Limpar")) } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { container.appScope.launch { container.settings.addRecentSearch(q) } }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).focusRequester(focus),
            shape = RoundedCornerShape(4.dp),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            labels.forEach { (k, label) ->
                Pill(label, kind == k, {
                    // Formatos são diferentes para anime e mangá.
                    if ((k == SearchKind.ANIME || k == SearchKind.MANGA) && k != kind) filters = filters.copy(formats = emptySet())
                    kind = k
                })
            }
        }
        val text = q.trim()
        if (media && filters.canSearch(text)) PagedList(vm, nav)
        else if (text.length < 2) Column(Modifier.verticalScroll(rememberScrollState())) {
            if (recents.isNotEmpty()) RecentSearchChips(recents, onPick = { q = it }, onRemove = { r ->
                container.appScope.launch { container.settings.removeRecentSearch(r) }
            })
            else EmptyState(if (media) t("Digite pelo menos duas letras ou use os filtros.") else t("Digite pelo menos duas letras."))
            if (media) FilterHistoryChips(filterHistory, onPick = { filters = it }, onRemove = { f ->
                container.appScope.launch { container.settings.removeFilterHistory(f) }
            })
        }
        else PersonList(people, text to kind) { h ->
            when (kind) {
                SearchKind.CHARACTER -> nav.character(h.id)
                SearchKind.STUDIO -> nav.studio(h.id)
                SearchKind.STAFF -> nav.staff(h.id)
                else -> h.url?.let { u -> runCatching { uri.openUri(u) } }
            }
        }
    }
    if (filterSheet) SearchFilterSheet(
        if (kind == SearchKind.MANGA) MediaKind.MANGA else MediaKind.ANIME, filters,
        onChange = { filters = it },
        // Ao fechar a folha, os filtros escolhidos entram nos filtros recentes.
        onDismiss = { filterSheet = false; if (filters.activeCount > 0) container.appScope.launch { container.settings.pushFilterHistory(filters) } },
    )
}

private val ANIME_FORMATS = listOf("TV", "TV_SHORT", "MOVIE", "OVA", "ONA", "SPECIAL", "MUSIC")
private val MANGA_FORMATS = listOf("MANGA", "NOVEL", "ONE_SHOT")

/** Folha de filtros da busca: ordem, formato, gêneros, tags e esconder o que já está na lista. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SearchFilterSheet(
    kind: MediaKind,
    filters: dev.viko.listaanimes.domain.SearchFilters,
    onChange: (dev.viko.listaanimes.domain.SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val p = AppTheme.palette
    val gvm = appViewModel { GenresViewModel(it) }
    val genres by gvm.genres.collectAsStateWithLifecycle()
    val tags by gvm.tags.collectAsStateWithLifecycle()
    var tagQuery by remember { mutableStateOf("") }
    androidx.compose.material3.ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = p.background,
        shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp), dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Filtros"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (filters.activeCount > 0) androidx.compose.material3.TextButton(onClick = { onChange(dev.viko.listaanimes.domain.SearchFilters()) }) {
                    Text(t("Limpar"), color = p.accent)
                }
            }
            FilterLabel(t("Ordenar por"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Seta para baixo: decrescente (mais popular, maior nota, mais recente primeiro). Relevância não tem sentido.
                dev.viko.listaanimes.domain.SearchSort.entries.forEach { o ->
                    Pill(o.label, filters.sort == o, { onChange(filters.copy(sort = o)) }, icon = if (o.key != null) androidx.compose.material.icons.Icons.Filled.ArrowDownward else null)
                }
            }
            FilterLabel(t("Formato"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                (if (kind == MediaKind.ANIME) ANIME_FORMATS else MANGA_FORMATS).forEach { f ->
                    Pill(Labels.format(f), f in filters.formats, { onChange(filters.copy(formats = filters.formats.toggle(f))) })
                }
            }
            FilterLabel(t("Gêneros"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                genres.forEach { g -> Pill(g, g in filters.genres, { onChange(filters.copy(genres = filters.genres.toggle(g))) }) }
            }
            FilterLabel(t("Tags"))
            OutlinedTextField(
                tagQuery, { tagQuery = it }, placeholder = { Text(t("Procurar tag")) }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp), shape = RoundedCornerShape(14.dp),
            )
            val shownTags = (filters.tags.toList() + tags.map { it.name }.filter { tagQuery.isNotBlank() && it.contains(tagQuery.trim(), ignoreCase = true) && it !in filters.tags }.take(20))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                shownTags.forEach { tg -> Pill(tg, tg in filters.tags, { onChange(filters.copy(tags = filters.tags.toggle(tg))) }) }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(8.dp)).clickable { onChange(filters.copy(hideOnList = !filters.hideOnList)) }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(t("Esconder o que já está na minha lista"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                androidx.compose.material3.Switch(
                    checked = filters.hideOnList, onCheckedChange = { onChange(filters.copy(hideOnList = it)) },
                    colors = androidx.compose.material3.SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.background),
                )
            }
            androidx.compose.material3.Button(
                onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.background),
            ) { Text(t("Ver resultados")) }
        }
    }
}

@Composable
private fun FilterLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))


@Composable
private fun RecentSearchChips(recents: List<String>, onPick: (String) -> Unit, onRemove: (String) -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(t("Buscas recentes"), style = MaterialTheme.typography.labelLarge, color = p.textSecondary, modifier = Modifier.padding(bottom = 8.dp))
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            recents.forEach { r ->
                Row(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).clickable { onPick(r) }.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(r, style = MaterialTheme.typography.bodyMedium)
                    IconButton(onClick = { onRemove(r) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, t("Remover"), tint = p.textTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** Filtros recentes: tocar reaplica, X remove. Vazio, mostra a Mimi dormindo. */
@Composable
private fun FilterHistoryChips(
    history: List<dev.viko.listaanimes.domain.SearchFilters>,
    onPick: (dev.viko.listaanimes.domain.SearchFilters) -> Unit,
    onRemove: (dev.viko.listaanimes.domain.SearchFilters) -> Unit,
) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(t("Filtros recentes"), style = MaterialTheme.typography.labelLarge, color = p.textSecondary, modifier = Modifier.padding(bottom = 8.dp))
        if (history.isEmpty()) {
            FilterHistoryEmpty()
            return@Column
        }
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            history.forEach { f ->
                Row(
                    Modifier.clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).clickable { onPick(f) }.padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.FilterList, null, tint = p.accent, modifier = Modifier.size(14.dp))
                    Text(
                        dev.viko.listaanimes.domain.FilterHistory.label(f, hiddenLabel = t("fora da lista")),
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 6.dp),
                    )
                    IconButton(onClick = { onRemove(f) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, t("Remover"), tint = p.textTertiary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterHistoryEmpty() {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(
            dev.viko.listaanimes.ui.components.rememberPokeSprite("04_deitada_sonolenta") ?: androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.mimi_lying_outline), null,
            modifier = Modifier.size(width = 126.dp, height = 96.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(AppTheme.palette.textTertiary),
        )
        Text(t("Seus filtros recentes aparecem aqui."), style = MaterialTheme.typography.bodyMedium, color = AppTheme.palette.textTertiary, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun GridButton() {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val s = dev.viko.listaanimes.ui.components.LocalSettings.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    dev.viko.listaanimes.ui.components.LayoutToggle(s.gridLayout) { scope.launch { c.settings.setGridLayout(!s.gridLayout) } }
}

/** Sorteia uma obra (com os filtros dados) que ainda não está na lista e abre o detalhe. */
@Composable
fun RandomButton(kind: MediaKind, genres: List<String>, tags: List<String>, nav: Nav) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val onList = LocalListStatus.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val spin by androidx.compose.animation.core.animateFloatAsState(if (busy) 720f else 0f, androidx.compose.animation.core.tween(if (busy) 900 else 0), label = "dice")
    IconButton(enabled = !busy, onClick = {
        busy = true
        scope.launch {
            try { c.media.random(kind, genres, tags, onList.keys)?.let { nav.detail(it.id) } } catch (_: Exception) {} finally { busy = false }
        }
    }) {
        Icon(androidx.compose.material.icons.Icons.Outlined.Casino, t("Sortear"), tint = AppTheme.palette.accent,
            modifier = Modifier.graphicsLayer { rotationZ = spin })
    }
}

/** Aviso enquanto o app espera o AniList liberar novas buscas (limite por minuto). */
@Composable
fun RateLimitNotice() {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val until by c.api.rateLimit.waitingUntil.collectAsStateWithLifecycle()
    val end = until ?: return
    var left by remember(end) { mutableStateOf(((end - System.currentTimeMillis()) / 1000).coerceAtLeast(1)) }
    LaunchedEffect(end) {
        while (left > 0) { delay(1000); left = ((end - System.currentTimeMillis()) / 1000).coerceAtLeast(0) }
    }
    MessageBar(t("O AniList limita as buscas por minuto. Continuando em {0} s.", left))
}
