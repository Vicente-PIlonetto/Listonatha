package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.panel
import dev.viko.listaanimes.i18n.t
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.graphicsLayer
import dev.viko.listaanimes.ui.components.enterAnimation
import dev.viko.listaanimes.ui.components.pressable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.DiscoverSection
import androidx.compose.material.icons.outlined.Close
import androidx.compose.ui.focus.focusRequester
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.PosterRow
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class DiscoverViewModel(private val c: AppContainer) : ViewModel() {
    val kind = MutableStateFlow(MediaKind.ANIME)
    val country = MutableStateFlow<String?>(null)
    val formats = MutableStateFlow<List<String>>(emptyList())
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    private val cacheKey = combine(kind, country, formats) { k, ct, f ->
        if (k == MediaKind.ANIME) "anime" else c.media.mangaDiscoverKey(ct, f)
    }
    val sections = cacheKey.flatMapLatest { c.media.observeDiscover(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val recs = kind.flatMapLatest { c.media.observeRecommendations(it) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val loadedKeys = mutableSetOf<String>()
    private val recsLoaded = mutableSetOf<MediaKind>()

    /** Carrega cada combinação uma vez por abertura; recomendações uma vez por tipo. */
    fun ensureLoaded() {
        val key = if (kind.value == MediaKind.ANIME) "anime" else c.media.mangaDiscoverKey(country.value, formats.value)
        if (loadedKeys.add(key)) refresh(withRecs = recsLoaded.add(kind.value))
    }

    fun refresh(withRecs: Boolean = true) = viewModelScope.launch {
        loading.value = true
        try {
            val k = kind.value
            if (k == MediaKind.ANIME) c.media.refreshDiscoverAnime() else c.media.refreshDiscoverManga(country.value, formats.value)
            if (withRecs) {
                val entries = c.db.entries().getAll(k)
                val media = c.db.media().getAll(entries.map { it.mediaId }).associateBy { it.id }
                val specials = c.db.specials().all().associate { it.mediaId to it.position }
                c.media.refreshRecommendations(k, entries.mapNotNull { e -> media[e.mediaId]?.let { e to it } }, specials, entries.map { it.mediaId }.toSet())
            }
            error.value = null
        } catch (e: Exception) {
            error.value = e.toUserMessage()
        } finally { loading.value = false }
    }
}

@Composable
fun DiscoverScreen(nav: Nav) {
    val st = dev.viko.listaanimes.ui.components.LocalSettings.current
    val hentai = dev.viko.listaanimes.domain.AdultMode.tabOn(st.showAdult, st.hentaiTab)
    val pager = androidx.compose.foundation.pager.rememberPagerState { if (hentai) 3 else 2 }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val p = AppTheme.palette
    val kind = MediaKind.entries.getOrElse(pager.currentPage) { MediaKind.ANIME }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Descobrir")) {
            RandomButton(kind, emptyList(), emptyList(), nav)
            IconButton(onClick = { nav.genres(kind) }) {
                Icon(androidx.compose.material.icons.Icons.Outlined.Tune, t("Gêneros e tags"), tint = p.accent)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            dev.viko.listaanimes.ui.components.PagerSegmented(pager, listOfNotNull(t("Anime"), t("Mangá"), t("Hentai").takeIf { hentai }))
            Spacer(Modifier.width(12.dp))
            if (pager.currentPage < 2) Row(
                Modifier.weight(1f).height(38.dp).panel(6.dp)
                    .clickable { nav.search(kind) }.padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, null, tint = p.textTertiary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("Buscar"), color = p.textTertiary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = dev.viko.listaanimes.ui.components.warmPages(pager)) { page ->
            if (page == 2) HentaiPage(nav) else DiscoverPage(nav, MediaKind.entries[page])
        }
    }
}

@Composable
private fun DiscoverPage(nav: Nav, pageKind: MediaKind) {
    val vm = appViewModel(key = "discover-$pageKind") { DiscoverViewModel(it).apply { kind.value = pageKind } }
    val kind by vm.kind.collectAsStateWithLifecycle()
    val country by vm.country.collectAsStateWithLifecycle()
    val formats by vm.formats.collectAsStateWithLifecycle()
    val sections by vm.sections.collectAsStateWithLifecycle()
    val recs by vm.recs.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    val p = AppTheme.palette
    LaunchedEffect(kind, country, formats) { vm.ensureLoaded() }

    Column(Modifier.fillMaxSize()) {
        error?.let { MessageBar(it) }
        dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = loading && sections != null, onRefresh = { vm.refresh() }, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize()) {
                val trending = sections?.firstOrNull { it.key == "trending" }?.items.orEmpty()
                if (trending.isNotEmpty() && !s.minimal) item(key = "hero") { Box(Modifier.enterAnimation(0, distance = 40.dp)) { HeroCarousel(trending.take(8), kind) { m, k -> nav.detail(m.id, k) } } }
                if (sections == null) item {
                    Column {
                        dev.viko.listaanimes.ui.components.SkeletonBox(null, 220.dp, Modifier.padding(20.dp), radius = 20.dp)
                        repeat(2) {
                            dev.viko.listaanimes.ui.components.SkeletonBox(140.dp, 16.dp, Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp))
                            dev.viko.listaanimes.ui.components.SkeletonPosterRow()
                        }
                    }
                }
                if (kind == MediaKind.MANGA) {
                    item {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill(t("Todas as origens"), country == null, { vm.country.value = null })
                            listOf("JP", "KR", "CN").forEach { ct -> Pill(Labels.country(ct), country == ct, { vm.country.value = if (country == ct) null else ct }) }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Labels.mangaFormats.forEach { f ->
                                Pill(Labels.format(f), f in formats, { vm.formats.value = if (f in formats) formats - f else formats + f })
                            }
                        }
                    }
                }
                val list = sections
                if (list == null && !loading) item { EmptyState(LOAD_ERROR) }
                list.orEmpty().forEachIndexed { si, sec ->
                    if (sec.items.isEmpty() || (sec.key == "trending" && !s.minimal)) return@forEachIndexed
                    item(key = "sec-${sec.key}") {
                        Column(Modifier.enterAnimation(si)) {
                        SectionHeader(sec.title, action = t("ver tudo"), onAction = { seeAll(nav, sec, kind, country, formats) })
                        PosterRow(sec.items, "d${kind.name}${sec.key}") { m, k -> nav.detail(m.id, k) }
                        }
                    }
                }
                recs.orEmpty().forEach { g ->
                    item(key = "rec-${g.because.id}") {
                        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(t("Porque você deu "), style = MaterialTheme.typography.titleSmall)
                            ScoreView(g.scoreRaw, g.special, s.primaryScore, null, ScoreSize.Small)
                            Text(t(" para {0}", g.because.title(s.titleLanguage)), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        PosterRow(g.items, "rec${g.because.id}") { m, k -> nav.detail(m.id, k) }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

private fun seeAll(nav: Nav, sec: DiscoverSection, kind: MediaKind, country: String?, formats: List<String>) {
    when (sec.key) {
        "season" -> nav.season(next = false)
        "nextSeason" -> nav.season(next = true)
        else -> nav.browse(sec.key, kind, country, formats)
    }
}


/** Carrossel grande no topo: banner da obra, avança sozinho, o fundo pega a cor da capa. */
@Composable
private fun HeroCarousel(items: List<dev.viko.listaanimes.domain.Media>, kind: MediaKind, prefix: String = "hero", onClick: (dev.viko.listaanimes.domain.Media, String) -> Unit) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val pager = androidx.compose.foundation.pager.rememberPagerState { items.size }
    LaunchedEffect(pager, items.size) {
        while (true) {
            kotlinx.coroutines.delay(5000)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % items.size, animationSpec = androidx.compose.animation.core.tween(700))
        }
    }
    Column(Modifier.padding(top = 8.dp)) {
        androidx.compose.foundation.pager.HorizontalPager(
            pager, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), pageSpacing = 12.dp,
        ) { page ->
            val m = items[page]
            val tint = dev.viko.listaanimes.ui.theme.rememberCoverTint(m.coverColor)
            val off = ((pager.currentPage - page) + pager.currentPageOffsetFraction)
            val k = dev.viko.listaanimes.ui.components.coverKey("$prefix${kind.name}", m.id)
            Box(
                Modifier.fillMaxWidth().height(220.dp)
                    .graphicsLayer {
                        val f = 1f - (kotlin.math.abs(off).coerceIn(0f, 1f) * 0.08f)
                        scaleX = f; scaleY = f
                    }
                    .clip(RoundedCornerShape(8.dp)).background(tint.copy(alpha = 0.3f))
                    .pressable(onClick = { onClick(m, k) }),
            ) {
                coil3.compose.AsyncImage(
                    m.banner ?: m.coverLarge, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().graphicsLayer { translationX = off * size.width * 0.25f }.then(with(dev.viko.listaanimes.ui.components.LocalSettings.current) { if (m.isAdult && blurAdult) Modifier.blur(30.dp) else Modifier }),
                )
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
                    0.35f to androidx.compose.ui.graphics.Color.Transparent, 1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.85f),
                )))
                Row(Modifier.align(Alignment.BottomStart).padding(14.dp), verticalAlignment = Alignment.Bottom) {
                    dev.viko.listaanimes.ui.components.Cover(m.coverLarge, 64.dp, placeholder = m.coverColor, adult = m.isAdult, sharedKey = k)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(t("Em alta · #{0}", page + 1), style = MaterialTheme.typography.labelMedium, color = tint)
                        Text(m.title(s.titleLanguage), style = MaterialTheme.typography.titleLarge, color = androidx.compose.ui.graphics.Color.White, maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(Labels.format(m.format).takeIf { it.isNotEmpty() }, m.averageScore?.let { "$it%" }, m.genres.take(2).joinToString(", ").takeIf { it.isNotEmpty() }).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f), maxLines = 1,
                        )
                    }
                }
            }
        }
        // Pontinhos da página.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.Center) {
            repeat(items.size) { i ->
                val sel = i == pager.currentPage
                val w by androidx.compose.animation.core.animateDpAsState(if (sel) 18.dp else 6.dp, label = "dot")
                Box(Modifier.padding(horizontal = 3.dp).height(6.dp).width(w).clip(RoundedCornerShape(3.dp)).background(if (sel) p.accent else p.divider))
            }
        }
    }
}


/** Aba Hentai do Descobrir (#152): busca e populares só de obras adultas. Some se o 18+ ou a aba forem desligados. */
class HentaiViewModel(private val c: dev.viko.listaanimes.AppContainer) : androidx.lifecycle.ViewModel() {
    val query = kotlinx.coroutines.flow.MutableStateFlow("")
    /** Animes ou mangás adultos: a aba separa os dois, como o resto do Descobrir. */
    val kind = kotlinx.coroutines.flow.MutableStateFlow(MediaKind.ANIME)
    val items = kotlinx.coroutines.flow.MutableStateFlow<List<dev.viko.listaanimes.domain.Media>>(emptyList())
    val loading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val error = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private var page = 0
    private var hasNext = true
    private var job: kotlinx.coroutines.Job? = null

    /** Fileiras do topo (sem busca), no mesmo formato do Descobrir de anime e mangá: em alta vira o carrossel. */
    val sections = kotlinx.coroutines.flow.MutableStateFlow<List<DiscoverSection>?>(null)
    val sectionsLoading = kotlinx.coroutines.flow.MutableStateFlow(false)

    init { loadSections() }

    fun loadSections() = viewModelScope.launch {
        sectionsLoading.value = true
        try {
            val presets = listOf(
                "trending" to t("Em alta"), "popular" to t("Mais populares"), "top" to t("Mais bem avaliados"), "recent" to t("Recém-adicionados"),
            )
            sections.value = kotlinx.coroutines.coroutineScope {
                presets.map { (key, title) ->
                    async {
                        val r = c.media.browse(dev.viko.listaanimes.data.repo.BrowseParams(kind.value, hentaiPresetSort(key), adultOnly = true), 1)
                        DiscoverSection(key, title, r.items)
                    }
                }.awaitAll()
            }
            error.value = null
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() }
        finally { sectionsLoading.value = false }
    }

    fun setKind(k: MediaKind) {
        if (kind.value == k) return
        kind.value = k; sections.value = null; loadSections()
        if (query.value.isNotBlank()) reload()
    }

    fun setQuery(q: String) { query.value = q; if (q.isBlank()) { job?.cancel(); items.value = emptyList(); loading.value = false } else reload() }

    fun reload() {
        job?.cancel(); page = 0; hasNext = true; items.value = emptyList(); more()
    }

    fun more() {
        if (loading.value && job?.isActive == true || !hasNext) return
        val q = query.value.trim()
        job = viewModelScope.launch {
            if (q.isNotEmpty()) kotlinx.coroutines.delay(350)
            loading.value = true
            try {
                val params = dev.viko.listaanimes.data.repo.BrowseParams(
                    kind.value, if (q.isEmpty()) listOf("POPULARITY_DESC") else listOf("SEARCH_MATCH"), search = q.ifEmpty { null }, adultOnly = true,
                )
                val r = c.media.browse(params, page + 1)
                page += 1; hasNext = r.hasNext
                items.value = (items.value + r.items).distinctBy { it.id }
                error.value = null
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { error.value = e.toUserMessage() }
            finally { loading.value = false }
        }
    }
}

internal fun hentaiPresetSort(preset: String) = when (preset) {
    "trending" -> listOf("TRENDING_DESC", "POPULARITY_DESC")
    "recent" -> listOf("ID_DESC")
    "top" -> listOf("SCORE_DESC")
    else -> listOf("POPULARITY_DESC")
}

@Composable
private fun HentaiPage(nav: Nav) {
    val vm = appViewModel(key = "hentai") { HentaiViewModel(it) }
    val q by vm.query.collectAsStateWithLifecycle()
    val items by vm.items.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val sections by vm.sections.collectAsStateWithLifecycle()
    val sectionsLoading by vm.sectionsLoading.collectAsStateWithLifecycle()
    val kind by vm.kind.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    val minimal = LocalSettings.current.minimal
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val nearEnd by androidx.compose.runtime.remember { androidx.compose.runtime.derivedStateOf { grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it >= grid.layoutInfo.totalItemsCount - 6 } == true } }
    androidx.compose.runtime.LaunchedEffect(nearEnd) { if (nearEnd && items.isNotEmpty() && q.isNotBlank()) vm.more() }
    Column(Modifier.fillMaxSize()) {
        // Uma linha só: Anime/Mangá e a lupa; tocar na lupa vira um campo compacto no mesmo lugar.
        val searchingState = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(q.isNotBlank()) }
        var searching by searchingState
        val focus = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
        Row(Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!searching) {
                Pill(t("Anime"), kind == MediaKind.ANIME, { vm.setKind(MediaKind.ANIME) })
                Spacer(Modifier.width(6.dp))
                Pill(t("Mangá"), kind == MediaKind.MANGA, { vm.setKind(MediaKind.MANGA) })
                Spacer(Modifier.weight(1f))
                androidx.compose.material3.IconButton(onClick = { searching = true }) { Icon(Icons.Outlined.Search, t("Buscar hentai")) }
            } else {
                Row(
                    Modifier.weight(1f).height(40.dp).panel(8.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Search, null, tint = p.textSecondary, modifier = Modifier.size(18.dp))
                    Box(Modifier.weight(1f).padding(start = 8.dp)) {
                        if (q.isEmpty()) Text(if (kind == MediaKind.ANIME) t("Buscar hentai") else t("Buscar mangá adulto"), style = MaterialTheme.typography.bodyMedium, color = p.textTertiary)
                        androidx.compose.foundation.text.BasicTextField(
                            q, vm::setQuery, singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = p.text),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(p.accent), modifier = Modifier.fillMaxWidth().focusRequester(focus),
                        )
                    }
                }
                LaunchedEffect(Unit) { focus.requestFocus() }
                androidx.compose.material3.IconButton(onClick = { vm.setQuery(""); searching = false }) { Icon(Icons.Outlined.Close, t("Fechar busca")) }
            }
        }
        error?.let { dev.viko.listaanimes.ui.components.MessageBar(it, t("Tentar de novo")) { if (q.isBlank()) vm.loadSections() else vm.reload() } }
        if (q.isBlank()) {
            // Mesmo formato do Descobrir: carrossel com as em alta e fileiras com "ver tudo".
            dev.viko.listaanimes.ui.components.AppRefreshBox(isRefreshing = sectionsLoading && sections != null, onRefresh = { vm.loadSections() }, modifier = Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize()) {
                    val trending = sections?.firstOrNull { it.key == "trending" }?.items.orEmpty()
                    if (trending.isNotEmpty() && !minimal) item(key = "hero") { Box(Modifier.enterAnimation(0, distance = 40.dp)) { HeroCarousel(trending.take(8), kind, "hentai") { m, k -> nav.detail(m.id, k) } } }
                    if (sections == null) item {
                        Column {
                            dev.viko.listaanimes.ui.components.SkeletonBox(null, 220.dp, Modifier.padding(20.dp), radius = 20.dp)
                            repeat(2) {
                                dev.viko.listaanimes.ui.components.SkeletonBox(140.dp, 16.dp, Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp))
                                dev.viko.listaanimes.ui.components.SkeletonPosterRow()
                            }
                        }
                    }
                    sections.orEmpty().forEachIndexed { si, sec ->
                        if (sec.items.isEmpty() || (sec.key == "trending" && !minimal)) return@forEachIndexed
                        item(key = "hsec-${kind.name}-${sec.key}") {
                            Column(Modifier.enterAnimation(si)) {
                                SectionHeader(sec.title, action = t("ver tudo"), onAction = { nav.browse("h-${sec.key}", kind) })
                                // filter = false: aqui só entram obras adultas, o filtro comum esconderia todas.
                                PosterRow(sec.items, "dh${kind.name}${sec.key}", filter = false) { m, k -> nav.detail(m.id, k) }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        } else androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            androidx.compose.foundation.lazy.grid.GridCells.Adaptive(108.dp), Modifier.fillMaxSize(), state = grid,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(items.size, key = { items[it].id }) { i ->
                val m = items[i]
                val k = dev.viko.listaanimes.ui.components.coverKey("hentai", m.id)
                dev.viko.listaanimes.ui.components.PosterCard(m, { nav.detail(m.id, k) }, width = 108.dp, sharedKey = k)
            }
            if (loading) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator(color = p.accent, modifier = Modifier.size(24.dp)) }
            }
            if (!loading && items.isEmpty() && error == null) item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                dev.viko.listaanimes.ui.components.EmptyState(t("Nada encontrado."))
            }
        }
    }
}
