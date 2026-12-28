package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.buttonGlow
import dev.viko.listaanimes.ui.components.panel
import androidx.compose.animation.core.animateFloat
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.foundation.layout.heightIn
import dev.viko.listaanimes.i18n.t
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.automirrored.outlined.List
import kotlin.math.roundToInt
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Share
import dev.viko.listaanimes.ui.components.enterAnimation
import dev.viko.listaanimes.ui.components.bounceOn
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.components.icon
import dev.viko.listaanimes.ui.theme.tinted
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.AsyncImage
import kotlinx.coroutines.flow.first
import coil3.request.transformations
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.db.ReviewEntity
import dev.viko.listaanimes.data.repo.MediaDetail
import dev.viko.listaanimes.data.repo.StreamLink
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.ProgressRules
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.EntryEditorSheet
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.PlusOneButton
import dev.viko.listaanimes.ui.components.PosterCard
import dev.viko.listaanimes.ui.components.PosterRow
import dev.viko.listaanimes.ui.components.ScorePickerSheet
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.countdown
import dev.viko.listaanimes.ui.components.nowEpoch
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class DetailViewModel(private val c: AppContainer, val id: Int) : ViewModel() {
    private fun <T> Flow<T>.state(initial: T) = stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    val detail = c.media.observeDetail(id).state(null)
    val media = c.media.observeMedia(id).state(null)
    val entry = c.lists.observeEntry(id).state(null)
    val myReview = c.reviews.observeMineFor(id).state(null)
    val others = c.reviews.observeOthers(id).state(emptyList())
    /** Episódios vistos desta obra: refeito a cada marcação no app e quando as atividades do AniList chegam. */
    val history = MutableStateFlow<List<dev.viko.listaanimes.domain.TimelineItem>>(emptyList())
    val historyLoading = MutableStateFlow(false)
    val historyError = MutableStateFlow<String?>(null)
    private var historyFetched = false
    private suspend fun rebuildHistory() { history.value = c.activityHistory.timeline(id).items }

    /** Ao abrir a seção: um pedido só por visita. */
    fun loadHistory() {
        if (historyFetched || historyLoading.value) return
        viewModelScope.launch {
            historyLoading.value = true
            try { c.activityHistory.refreshMedia(id); historyFetched = true; historyError.value = null; rebuildHistory() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { historyError.value = e.toUserMessage() }
            finally { historyLoading.value = false }
        }
    }
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    val notFound = MutableStateFlow(false)
    val message = MutableStateFlow<String?>(null)
    val friends = MutableStateFlow<List<dev.viko.listaanimes.data.repo.FriendEntry>>(emptyList())
    /** Ordem da franquia: buscada quando a folha abre. */
    val franchise = MutableStateFlow<List<dev.viko.listaanimes.domain.Franchise.Item>?>(null)
    val franchiseError = MutableStateFlow<String?>(null)
    private var franchiseJob: kotlinx.coroutines.Job? = null
    fun loadFranchise(m: Media) {
        if (franchise.value != null || franchiseJob?.isActive == true) return
        franchiseJob = viewModelScope.launch {
            try { franchise.value = c.media.franchise(m); franchiseError.value = null }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { franchiseError.value = e.toUserMessage() }
        }
    }

    /** Números gerais do AniList: só buscados quando a aba Estatísticas abre. */
    val stats = MutableStateFlow<dev.viko.listaanimes.data.repo.MediaStats?>(null)
    val statsError = MutableStateFlow<String?>(null)
    private var statsJob: kotlinx.coroutines.Job? = null

    fun loadStats() {
        if (stats.value != null || statsJob?.isActive == true) return
        statsJob = viewModelScope.launch {
            try { stats.value = c.social.mediaStats(id); statsError.value = null }
            catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { statsError.value = e.toUserMessage() }
        }
    }

    init {
        refresh()
        viewModelScope.launch { c.lists.progressHistory(id).collect { rebuildHistory() } }
        if (c.auth.token() != null) viewModelScope.launch { runCatching { friends.value = c.social.friendsOnMedia(id) } }
    }

    fun refresh() = viewModelScope.launch {
        loading.value = true
        try {
            c.media.refreshDetail(id, c.settings.viewerIdNow())
            error.value = null
        } catch (e: Exception) {
            error.value = if (detail.value == null) e.toUserMessage() else null
            notFound.value = detail.value == null && (e as? dev.viko.listaanimes.data.api.ApiException)?.kind == dev.viko.listaanimes.data.api.ApiErrorKind.NOT_FOUND
        } finally { loading.value = false }
    }

    fun increment() = viewModelScope.launch { c.lists.increment(id) }
    fun setProgress(v: Int) = viewModelScope.launch { c.lists.setProgress(id, v) }
    fun save(e: ListEntry, special: Int?) = viewModelScope.launch { c.lists.save(e, special) }
    fun add(m: Media, status: ListStatus) = viewModelScope.launch { c.lists.add(m, status) }
    fun remove() = viewModelScope.launch { c.lists.remove(id) }
    fun setScore(raw: Int, special: Int?) = viewModelScope.launch {
        val e = c.db.entries().get(id) ?: return@launch
        c.lists.save(e.copy(scoreRaw = raw), special)
    }
    fun toggleFavourite(m: Media) = viewModelScope.launch {
        try { c.lists.toggleFavourite(m) } catch (e: Exception) {
            message.value = t("Não foi possível alterar o favorito.")
        }
    }
}


@Composable
fun DetailScreen(nav: Nav, id: Int, coverKey: String? = null) {
    val vm = appViewModel(key = "detail-$id") { DetailViewModel(it, id) }
    val detail by vm.detail.collectAsStateWithLifecycle()
    val cached by vm.media.collectAsStateWithLifecycle()
    val entryRow by vm.entry.collectAsStateWithLifecycle()
    val myReview by vm.myReview.collectAsStateWithLifecycle()
    val others by vm.others.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val notFound by vm.notFound.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val friends by vm.friends.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val s = LocalSettings.current
    val p = AppTheme.palette
    val ctx = LocalContext.current
    var editor by remember { mutableStateOf(false) }
    var scorePicker by remember { mutableStateOf(false) }
    // Abas: visão geral, social (quem eu sigo e reviews) e estatísticas gerais do AniList.
    var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    val stats by vm.stats.collectAsStateWithLifecycle()
    val statsError by vm.statsError.collectAsStateWithLifecycle()
    LaunchedEffect(tab) { if (tab == 2) vm.loadStats() }
    var franchiseOpen by remember { mutableStateOf(false) }

    // Favorito e próximo episódio: o registro da obra no Room é o mais atual.
    val media = cached ?: detail?.media
    if (media == null) {
        Box(Modifier.fillMaxSize()) {
            if (notFound) dev.viko.listaanimes.ui.components.NotFoundState(error ?: t("Obra não encontrada"), Modifier.align(Alignment.Center))
            else if (error != null) Column(Modifier.statusBarsPadding().padding(top = 56.dp)) { MessageBar(error!!) }
            else dev.viko.listaanimes.ui.components.SkeletonDetail()
            IconButton(onClick = nav::back, modifier = Modifier.statusBarsPadding().padding(8.dp)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar")) }
        }
        return
    }
    val entry = entryRow?.entry
    val special = entryRow?.special?.position
    // Link ou tela guardada de uma obra 18+ com o 18+ desligado (e fora da sua lista): não abre.
    if (media.isAdult && !LocalSettings.current.showAdult && entry == null) {
        Column(Modifier.fillMaxSize().background(p.background)) {
            dev.viko.listaanimes.ui.components.TopBar("", onBack = nav::back)
            dev.viko.listaanimes.ui.components.EmptyState(t("Esta obra é 18+. Ligue \"Mostrar conteúdo 18+\" nas configurações para ver."))
        }
        return
    }
    // Desligado em Aparência: a página fica na cor do app, igual para toda obra.
    val coverTint = dev.viko.listaanimes.ui.theme.rememberCoverTint(media.coverColor)
    val tint = if (s.detailTint) coverTint else p.accent
    val reveal = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(media.coverColor) { reveal.animateTo(1f, androidx.compose.animation.core.tween(700)) }
    // Paleta tingida calculada uma vez; a entrada da cor anima só no desenho do fundo
    // (ler reveal.value dentro de drawBehind não recompõe a tela).
    val tinted = remember(tint, p, s.detailTint) { if (s.detailTint) p.tinted(tint, 0.10f) else p }
    val base = p

    // Durante a transição de abrir, só o cabeçalho (a capa voando, o título): o resto entra logo depois.
    // Montar tudo no primeiro quadro custava 60–110 ms e travava o começo da animação.
    // Saveable: ao voltar de outra tela para cá, já vem completo (e a rolagem volta ao lugar).
    var ready by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val navAnim = dev.viko.listaanimes.ui.components.LocalNavAnimScope.current
    LaunchedEffect(Unit) {
        if (ready) return@LaunchedEffect
        if (navAnim != null) kotlinx.coroutines.withTimeoutOrNull(450) {
            androidx.compose.runtime.snapshotFlow { navAnim.transition.isRunning }.first { running -> !running }
        }
        ready = true
    }
    // Depois da transição, a página entra em etapas, um bloco por quadro (ações, depois abas e informações,
    // depois o resto): montar tudo de uma vez custava ~50 ms num quadro só e dava um tranco no fim do deslize.
    var stage by remember { androidx.compose.runtime.mutableIntStateOf(if (ready) 3 else 0) }
    LaunchedEffect(ready) {
        if (!ready) return@LaunchedEffect
        while (stage < 3) { androidx.compose.runtime.withFrameNanos { }; stage++ }
    }

    CompositionLocalProvider(dev.viko.listaanimes.ui.theme.LocalPalette provides tinted, dev.viko.listaanimes.ui.components.LocalQuickEnter provides true) {
    LazyColumn(
        Modifier.fillMaxSize().drawBehind {
            with(base) { drawBackdrop() }
            // Com a página na cor da obra, a cor dela cobre o fundo do tema.
            if (tinted !== base) drawRect(tinted.background.copy(alpha = reveal.value))
        },
        state = listState,
    ) {
        item { CompositionLocalProvider(dev.viko.listaanimes.ui.components.LocalQuickEnter provides false) { Header(media, onSend = { nav.chat(it, media.url) }, detail, coverKey ?: dev.viko.listaanimes.ui.components.coverKey("detail", media.id), listState, onBack = nav::back, onImage = { b -> media.coverLarge?.let { c -> nav.image(c, media.banner, b, "listonatha-${media.id}") } }) } }
        error?.let { item { MessageBar(it) } }
        message?.let { item { MessageBar(it) } }
        if (ready) {
        if (stage >= 1) item {
            Actions(
                media = media, entry = entry, special = special,
                onAdd = { vm.add(media, it) },
                onIncrement = vm::increment, onSetProgress = vm::setProgress,
                onEdit = { editor = true }, onScore = { scorePicker = true },
                onFavourite = { vm.toggleFavourite(media) },
                onReview = { nav.reviewEditor(id) },
                onForum = { nav.forum(media.id, media.title(s.titleLanguage)) },
                lists = if (entry != null || dev.viko.listaanimes.ui.nav.LocalContainer.current.auth.token() != null) ({
                    // Listas personalizadas num ícone da fileira: a folha abre por cima, sem ocupar a página.
                    dev.viko.listaanimes.ui.components.CustomListsPicker(
                        media.kind, entry?.customLists, { l -> entry?.let { vm.save(it.withCustomLists(l), special) } },
                        media = media, inList = entry != null,
                    ) { count, open -> ActionIcon(Icons.AutoMirrored.Outlined.List, if (count > 0) t("Listas · {0}", count) else t("Listas"), open, active = count > 0) }
                }) else null,
            )
            ScoreLine(entry, special, media, detail)
            NextEpisode(media)
            Spacer(Modifier.height(8.dp))
        }
        if (stage >= 2) item(key = "tabs") {
            DetailTabs(tab, listOf(t("Visão geral"), if (friends.isEmpty()) t("Social") else t("Social · {0}", friends.size), t("Estatísticas"))) { tab = it }
        }
        if (stage < 2) {
            item(key = "wait") { Spacer(Modifier.height(320.dp)) }
        } else if (tab == 1) {
            if (friends.isNotEmpty()) item(key = "friends") { FriendsPanel(friends, media, entry) { nav.profile(it) } }
            item(key = "reviews-head") {
                SectionHeader(t("Reviews"), action = if (myReview == null && entry != null) t("escrever") else null, onAction = { nav.reviewEditor(id) })
            }
            myReview?.let { r -> item { ReviewRow(r, mine = true) { nav.reviewRead(r.id) } } }
            val guardReviews = s.spoilerGuard && dev.viko.listaanimes.ui.components.SpoilerRules.review(entry?.status)
            items(others, key = { it.id }) { r -> ReviewRow(r, mine = false, guarded = guardReviews) { nav.reviewRead(r.id) } }
            if (myReview == null && others.isEmpty()) item {
                Text(t("Nenhuma review."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(horizontal = 20.dp))
            }
            item { Spacer(Modifier.height(32.dp)) }
        } else if (tab == 2) {
            item(key = "stats") { StatsPanel(stats, statsError, media, detail, onRetry = vm::loadStats) }
            item { Spacer(Modifier.height(32.dp)) }
        } else {
        item { InfoBlock(media, detail, onGenre = { nav.genres(media.kind, genre = it) }, onTag = { nav.genres(media.kind, tag = it) }, onStudio = { nav.studio(it) }) }
        if (stage >= 3) {
        // Dados completos ainda vindo do AniList: o gatinho na cor da obra e o esqueleto do que vem.
        if (detail == null && error == null) item(key = "loading") { DetailLoading(tint) }
        detail?.let { d ->
            if (d.description.isNotBlank()) item { Synopsis(d.description) }
            if (d.links.isNotEmpty()) item { WhereToWatch(d.links, s.myServices) { link -> dev.viko.listaanimes.ui.components.StreamingApps.open(ctx, link.site, link.url) } }
            item { OpenInReader(media) }
            item { OpenInConnectors(media, s.connectors) }
            if (d.relations.isNotEmpty()) item {
                val hasLine = d.relations.any { it.type in dev.viko.listaanimes.domain.Franchise.FOLLOW && it.media.kind == media.kind }
                SectionHeader(t("Relações"))
                if (hasLine) WatchOrderButton(media.kind) { franchiseOpen = true; vm.loadFranchise(media) }
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(d.relations, key = { "${it.type}-${it.media.id}" }) { r ->
                        Column {
                            Text(Labels.relation(r.type), style = MaterialTheme.typography.labelSmall, color = p.textSecondary)
                            Spacer(Modifier.height(4.dp))
                            val k = dev.viko.listaanimes.ui.components.coverKey("rel$id", r.media.id)
                            PosterCard(r.media, { nav.detail(r.media.id, k) }, width = 96.dp, sharedKey = k)
                        }
                    }
                }
            }
            if (d.characters.isNotEmpty()) item {
                SectionHeader(t("Personagens"), action = t("ver todos"), onAction = { nav.cast(media.id, media.title(s.titleLanguage)) })
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(d.characters) { ch ->
                        Column(Modifier.width(72.dp).clip(RoundedCornerShape(6.dp)).pressable(onClick = { if (ch.id > 0) nav.character(ch.id) })) {
                            AsyncImage(ch.image, null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(72.dp, 96.dp).panel(4.dp))
                            Text(ch.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                            ch.role?.let { Text(if (it == "MAIN") dev.viko.listaanimes.i18n.tc("role", "Principal") else if (it == "SUPPORTING") t("Secundário") else t("Figurante"), style = MaterialTheme.typography.labelSmall, color = p.textTertiary) }
                        }
                    }
                }
            }
            // Staff (#64): quem fez a obra; tocar abre a página da pessoa.
            if (d.staff.any { it.id > 0 }) item {
                SectionHeader(t("Staff"), action = t("ver todos"), onAction = { nav.crew(media.id, media.title(s.titleLanguage)) })
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(d.staff.filter { it.id > 0 }.distinctBy { it.id }) { st ->
                        Column(Modifier.width(76.dp).clip(RoundedCornerShape(6.dp)).pressable(onClick = { nav.staff(st.id) }), horizontalAlignment = Alignment.CenterHorizontally) {
                            AsyncImage(st.image, null, contentScale = ContentScale.Crop,
                                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(32.dp)).background(p.surfaceAlt))
                            Text(st.name, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                            Text(d.staff.filter { it.id == st.id }.joinToString(", ") { dev.viko.listaanimes.domain.StaffRoles.baseRole(it.role) }, style = MaterialTheme.typography.labelSmall, color = p.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }
            if (d.recommendations.isNotEmpty()) item {
                SectionHeader(t("Recomendações"))
                PosterRow(d.recommendations, "drec$id") { m, k -> nav.detail(m.id, k) }
            }
        }
        if (history.isNotEmpty() || (entry?.progress ?: 0) > 0) item { ProgressHistory(vm, history, media.kind) }
        }
        item { Spacer(Modifier.height(32.dp)) }
        }
        } else item { DetailLoading(tint); Spacer(Modifier.height(320.dp)) }
    }

    if (editor && entry != null) EntryEditorSheet(
        media = media, initial = entry, initialSpecial = special, isNew = false,
        onDismiss = { editor = false },
        onSave = { e, sp -> vm.save(e, sp); editor = false },
        onRemove = { vm.remove(); editor = false },
    )
    if (franchiseOpen) FranchiseSheet(vm, media, onOpen = { id -> franchiseOpen = false; nav.detail(id) }, onDismiss = { franchiseOpen = false })
    if (scorePicker && entry != null) ScorePickerSheet(
        initialRaw = entry.scoreRaw, initialSpecial = special, system = s.primaryScore,
        onDismiss = { scorePicker = false },
        onSave = { vm.setScore(it.raw, it.special); scorePicker = false },
    )
    }
}

@Composable
private fun Header(media: Media, onSend: (dev.viko.listaanimes.data.repo.UserRef) -> Unit, detail: MediaDetail?, coverKey: String, listState: androidx.compose.foundation.lazy.LazyListState, onBack: () -> Unit, onImage: (banner: Boolean) -> Unit) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    Box(Modifier.fillMaxWidth().height(dev.viko.listaanimes.ui.components.headerHeight(if (s.minimal) 270.dp else 330.dp, 0.8f)).clipToBounds()) {
        if (!s.minimal) {
        // Fundo: banner (ou a própria capa) desfocado, com zoom e parallax ao rolar.
        // Desfoque já na imagem (SoftBlur): o Modifier.blur era refeito pela GPU a cada quadro e travava a abertura.
        val ctx0 = androidx.compose.ui.platform.LocalContext.current
        val strong = media.banner == null || (media.isAdult && LocalSettings.current.blurAdult)
        val bgUrl = media.banner ?: media.coverLarge
        val bgRequest = androidx.compose.runtime.remember(bgUrl, strong) {
            val builder: coil3.request.ImageRequest.Builder = coil3.request.ImageRequest.Builder(ctx0).data(bgUrl)
            builder.transformations(dev.viko.listaanimes.ui.components.SoftBlur(if (strong) 24 else 4)).build()
        }
        AsyncImage(
            bgRequest, null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
                .graphicsLayer {
                    val off = if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 600f
                    translationY = off * 0.45f
                    val z = 1.08f + off / 2500f
                    scaleX = z; scaleY = z
                }
                .background(p.surfaceAlt),
        )
        // Escurece até a cor do fundo para o texto ler bem.
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to p.background.copy(alpha = 0.15f), 0.45f to p.background.copy(alpha = 0.55f), 1f to p.background,
        )))
        }
        // Só a faixa acima da capa e do título abre o banner (ou a capa) em tela cheia; o resto do cabeçalho não reage.
        Box(Modifier.fillMaxWidth().height(140.dp).clickable(enabled = !s.minimal) { onImage(media.banner != null) })
        IconButton(
            onClick = onBack, modifier = Modifier.statusBarsPadding().padding(8.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = p.background.copy(alpha = 0.7f)),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar")) }
        val ctx = androidx.compose.ui.platform.LocalContext.current
        var sharing by remember { mutableStateOf(false) }
        IconButton(
            onClick = { sharing = true },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp),
            colors = IconButtonDefaults.iconButtonColors(containerColor = p.background.copy(alpha = 0.7f)),
        ) { Icon(Icons.Outlined.Share, t("Compartilhar")) }
        if (sharing) dev.viko.listaanimes.ui.components.ShareTitleSheet(
            media, onPerson = onSend, onOther = { shareMedia(ctx, media, media.title(s.titleLanguage)) }, onDismiss = { sharing = false },
        )
        Row(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
            Cover(media.coverLarge, 118.dp, Modifier.clickable { onImage(false) }, placeholder = media.coverColor, adult = media.isAdult, sharedKey = coverKey)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f).enterAnimation(1)) {
                Text(media.title(s.titleLanguage), style = MaterialTheme.typography.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                val alt = listOfNotNull(media.titleRomaji, media.titleEnglish, media.titleNative).distinct() - media.title(s.titleLanguage)
                alt.firstOrNull()?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoChip(Labels.format(media.format))
                    InfoChip(Labels.releaseStatus(media.status), accent = media.isReleasing)
                    media.averageScore?.let { avg -> dev.viko.listaanimes.ui.components.SixSevenTarget(avg) { InfoChip("$avg%") } }
                }
            }
        }
    }
    val alts = (listOfNotNull(media.titleRomaji, media.titleEnglish, media.titleNative).distinct() - media.title(s.titleLanguage)).drop(1)
    if (alts.isNotEmpty() || (media.synonyms.isNotEmpty() && detail != null)) {
        Text(
            (alts + media.synonyms.take(2)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, color = p.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun InfoChip(text: String, accent: Boolean = false) {
    if (text.isBlank()) return
    val p = AppTheme.palette
    Box(
        Modifier.panel(8.dp, if (accent) p.accent.copy(alpha = 0.2f) else p.surfaceAlt)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) { Text(text, style = MaterialTheme.typography.labelMedium, color = if (accent) p.accent else p.textSecondary, maxLines = 1) }
}

@Composable
private fun Actions(
    media: Media, entry: ListEntry?, special: Int?,
    onAdd: (ListStatus) -> Unit, onIncrement: () -> Unit, onSetProgress: (Int) -> Unit,
    onEdit: () -> Unit, onScore: () -> Unit, onFavourite: () -> Unit, onReview: () -> Unit, onForum: () -> Unit,
    lists: (@Composable () -> Unit)? = null,
) {
    val p = AppTheme.palette
    var addMenu by remember { mutableStateOf(false) }
    Column(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).enterAnimation(2).fillMaxWidth(),
    ) {
        dev.viko.listaanimes.ui.components.ThinDivider()
        Spacer(Modifier.height(14.dp))
        if (entry == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Fora da sua lista"), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, modifier = Modifier.weight(1f))
                Box {
                    androidx.compose.material3.Button(
                        onClick = { addMenu = true }, shape = dev.viko.listaanimes.ui.components.themeShape(), modifier = Modifier.buttonGlow(),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.background),
                    ) { Text(t("Adicionar")) }
                    androidx.compose.material3.DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                        listOf(ListStatus.PLANNING, ListStatus.CURRENT, ListStatus.COMPLETED, ListStatus.PAUSED, ListStatus.DROPPED).forEach {
                            androidx.compose.material3.DropdownMenuItem(
                                leadingIcon = { Icon(it.icon(media.kind), null, tint = dev.viko.listaanimes.ui.theme.statusColor(it)) },
                                text = { Text(it.label(media.kind)) }, onClick = { addMenu = false; onAdd(it) },
                            )
                        }
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val sc = dev.viko.listaanimes.ui.theme.statusColor(entry.status)
                Row(
                    Modifier.panel(8.dp, sc.copy(alpha = 0.18f)).clickable(onClick = onEdit)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dev.viko.listaanimes.ui.components.StatusIcon(entry.status, media.kind, sc, 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(entry.status.label(media.kind), style = MaterialTheme.typography.labelLarge, color = sc)
                }
                Spacer(Modifier.weight(1f))
                dev.viko.listaanimes.ui.components.AnimatedProgressText(
                    ProgressRules.progressText(entry, media) + if (media.kind == MediaKind.MANGA && entry.progressVolumes > 0) t(" · Vol. {0}", entry.progressVolumes) else "",
                    Mono.style(16, FontWeight.SemiBold), p.accent,
                )
                Spacer(Modifier.width(12.dp))
                PlusOneButton(
                    enabled = ProgressRules.canIncrement(entry, media), current = entry.progress, total = media.total,
                    unit = if (media.kind == MediaKind.ANIME) t("Episódio") else t("Capítulo"),
                    onIncrement = onIncrement, onSet = onSetProgress,
                )
            }
            media.total?.takeIf { it > 0 }?.let { total ->
                Spacer(Modifier.height(12.dp))
                dev.viko.listaanimes.ui.components.ProgressBar(entry.progress / total.toFloat(), p.accent, height = 3.dp)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (entry != null) {
                ActionIcon(Icons.Outlined.StarOutline, t("Nota"), onScore)
                ActionIcon(Icons.Outlined.Edit, t("Editar"), onEdit)
                ActionIcon(Icons.Outlined.RateReview, t("Review"), onReview)
            }
            ActionIcon(Icons.Outlined.Forum, t("Fórum"), onForum)
            lists?.invoke()
            ActionIcon(
                if (media.isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                if (media.isFavourite) t("Favorito") else t("Favoritar"), onFavourite, active = media.isFavourite,
            )
        }
        Spacer(Modifier.height(10.dp))
        dev.viko.listaanimes.ui.components.ThinDivider()
    }
}

@Composable
private fun ActionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, active: Boolean = false) {
    val p = AppTheme.palette
    Column(
        Modifier.clip(RoundedCornerShape(8.dp)).pressable(onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (active) p.accent else p.text, modifier = Modifier.size(22.dp).bounceOn(active))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) p.accent else p.textSecondary, maxLines = 1, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun ActionText(text: String, accent: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = if (accent) AppTheme.palette.accent else AppTheme.palette.text,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 8.dp),
    )
}

@Composable
private fun ScoreLine(entry: ListEntry?, special: Int?, media: Media, detail: MediaDetail?) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val avg = media.averageScore ?: detail?.meanScore
    if ((entry?.scoreRaw ?: 0) == 0 && avg == null) return
    Row(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (entry != null && entry.scoreRaw > 0) {
            Text(t("você "), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            ScoreView(entry.scoreRaw, special, s.primaryScore, s.secondaryScore, ScoreSize.Normal)
            if (avg != null) Text("  ·  ", style = Mono.style(12), color = p.textTertiary)
        }
        if (avg != null) {
            dev.viko.listaanimes.ui.components.SixSevenTarget(avg) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("AniList ", style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    Text("$avg", style = Mono.style(15, FontWeight.Medium), color = p.text)
                }
            }
        }
    }
}

@Composable
private fun NextEpisode(media: Media) {
    val ep = media.nextEpisode ?: return
    val at = media.nextAiringAt ?: return
    val left = at - nowEpoch()
    if (left <= 0) return
    val time = Instant.ofEpochSecond(at).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern(t("EEE, d MMM, HH:mm"), dev.viko.listaanimes.i18n.I18n.locale))
    Text(t("EP {0} em {1} · {2}", ep, countdown(left), time), style = Mono.style(13), color = AppTheme.palette.textSecondary, modifier = Modifier.padding(horizontal = 20.dp))
}

@Composable
private fun InfoBlock(media: Media, d: MediaDetail?, onGenre: (String) -> Unit, onTag: (String) -> Unit, onStudio: (Int) -> Unit) {
    val p = AppTheme.palette
    val rows = buildList {
        add(t("Formato") to Labels.format(media.format))
        if (media.kind == MediaKind.ANIME) {
            media.episodes?.let { add(t("Episódios") to "$it" + (media.duration?.let { d -> t(" · {0} min", d) } ?: "")) }
        } else {
            media.chapters?.let { add(t("Capítulos") to "$it") }
            media.volumes?.let { add(t("Volumes") to "$it") }
        }
        add(t("Status") to Labels.releaseStatus(media.status))
        if (media.season != null && media.seasonYear != null) add(t("Temporada") to "${Labels.season(media.season)} ${media.seasonYear}")
        else media.startYear?.let { add(t("Ano") to "$it") }
        // Com ids (cache novo) o estúdio vira link logo abaixo; sem ids, fica como texto.
        if (d?.studioRefs.isNullOrEmpty()) d?.studios?.takeIf { it.isNotEmpty() }?.let { add(t("Estúdio") to it.joinToString(", ")) }
        if (media.kind == MediaKind.MANGA) d?.staff?.filter { it.role.contains("Story", true) || it.role.contains("Art", true) }
            ?.takeIf { it.isNotEmpty() }?.let { add(t("Autores") to it.joinToString(", ") { s -> s.name }) }
        d?.source?.let { add(t("Origem") to Labels.source(it)) }
        media.country?.takeIf { media.kind == MediaKind.MANGA }?.let { add(t("País") to Labels.country(it)) }
    }.filter { it.second.isNotBlank() }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp).enterAnimation(3), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { (k, v) ->
            Row {
                Text(k, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.width(96.dp))
                Text(v, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        d?.studioRefs?.takeIf { it.isNotEmpty() }?.let { studios ->
            Row {
                Text(t("Estúdio"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.width(96.dp))
                androidx.compose.foundation.layout.FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    studios.forEach { st ->
                        Text(st.name, style = MaterialTheme.typography.bodySmall, color = p.accent,
                            modifier = Modifier.clickable { onStudio(st.id) })
                    }
                }
            }
        }
    }
    // Gêneros e tags em chips compactos; cada tag traz a relevância (%). Tocar abre a busca filtrada.
    val tags = d?.tags?.filter { !it.spoiler }?.sortedByDescending { it.rank }.orEmpty()
    if (media.genres.isNotEmpty() || tags.isNotEmpty()) {
        var all by remember { mutableStateOf(false) }
        val shown = if (all) tags else tags.take(TAGS_SHOWN)
        androidx.compose.foundation.layout.FlowRow(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp).enterAnimation(4),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            media.genres.forEach { g -> FilterChip(g, accent = true) { onGenre(g) } }
            shown.forEach { tag -> TagChip(tag.name, tag.rank) { onTag(tag.name) } }
            if (!all && tags.size > TAGS_SHOWN) FilterChip("+${tags.size - TAGS_SHOWN}", accent = false) { all = true }
        }
    }
}

private const val TAGS_SHOWN = 12

/** Chip de tag: nome e a porcentagem de relevância, ex. "Space 100%". */
@Composable
private fun TagChip(name: String, rank: Int, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(
        Modifier.panel(8.dp).pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
        Spacer(Modifier.width(6.dp))
        Text("$rank%", style = Mono.style(11), color = p.textTertiary)
    }
}

@Composable
private fun FilterChip(text: String, accent: Boolean, onClick: () -> Unit) {
    val p = AppTheme.palette
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = if (accent) p.accent else p.textSecondary,
        modifier = Modifier.panel(8.dp, if (accent) p.accent.copy(alpha = 0.15f) else p.surfaceAlt)
            .pressable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp),
    )
}

/** Episódios/capítulos vistos por dia, do mais recente para o mais antigo (app e AniList). */
@Composable
private fun ProgressHistory(vm: DetailViewModel, items: List<dev.viko.listaanimes.domain.TimelineItem>, kind: MediaKind) {
    var open by remember { mutableStateOf(false) }
    var all by remember { mutableStateOf(false) }
    val loading by vm.historyLoading.collectAsStateWithLifecycle()
    val error by vm.historyError.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    val locale = dev.viko.listaanimes.i18n.I18n.locale
    val fmt = remember(locale) { java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(locale) }
    val days = remember(items) { dev.viko.listaanimes.domain.ProgressTimeline.byDay(items, java.time.ZoneId.systemDefault()) }
    LaunchedEffect(open) { if (open) vm.loadHistory() }
    SectionHeader(t("Histórico"), days.size.takeIf { it > 0 }, collapsed = !open, onToggle = { open = !open })
    if (open) Column(Modifier.padding(horizontal = 20.dp).animateContentSize()) {
        (if (all) days else days.take(20)).forEach { d ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(timelineLabel(d.titles.first()), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Text(d.date.format(fmt), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            }
        }
        if (!all && days.size > 20) androidx.compose.material3.TextButton(onClick = { all = true }) { Text(t("Ver mais {0}", days.size - 20), color = p.accent) }
        when {
            error != null -> MessageBar(error!!, t("Tentar de novo")) { vm.loadHistory() }
            loading -> Text(t("Buscando no AniList…"), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(vertical = 6.dp))
            days.isEmpty() -> Text(t("O AniList não guardou as datas desta obra."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(vertical = 6.dp))
        }
    }
}

@Composable
private fun Synopsis(text: String) {
    var expanded by remember { mutableStateOf(false) }
    var shown by remember(text) { mutableStateOf(text) }
    SectionHeader(t("Sinopse"))
    dev.viko.listaanimes.ui.components.TranslateChip(text, { shown = it }, Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp))
    Text(
        shown,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = if (expanded) Int.MAX_VALUE else 6,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 20.dp).enterAnimation().animateContentSize().clickable { expanded = !expanded },
    )
}

/**
 * Linha de app externo (streaming ou leitor): ícone do app como ele é, nome, detalhe e a ação em texto discreto.
 * Sem fundo tingido pela marca: as linhas ficam num cartão neutro, como os grupos das Configurações.
 */
@Composable
private fun ExternalAppRow(
    icon: androidx.compose.ui.graphics.ImageBitmap?, iconUrl: Any?, letter: String,
    name: String, detail: String?, action: String, bold: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)? = null,
) {
    val p = AppTheme.palette
    Row(
        Modifier.fillMaxWidth().pressable(onClick = onClick, onLongClick = onLongClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            when {
                icon != null -> androidx.compose.foundation.Image(icon, null, modifier = Modifier.fillMaxSize())
                iconUrl != null -> AsyncImage(iconUrl, null, modifier = Modifier.fillMaxSize())
                else -> Text(letter, style = MaterialTheme.typography.titleMedium, color = p.textSecondary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal), maxLines = 1, overflow = TextOverflow.Ellipsis)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
        Spacer(Modifier.width(8.dp))
        Text(action, style = MaterialTheme.typography.labelMedium, color = p.textTertiary)
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.textTertiary, modifier = Modifier.size(18.dp))
    }
}

/** Cartão neutro com linhas separadas por um fio. */
@Composable
private fun <T> RowsCard(items: List<T>, row: @Composable (T) -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().panel(8.dp)) {
        items.forEachIndexed { i, item ->
            if (i > 0) androidx.compose.material3.HorizontalDivider(Modifier.padding(start = 58.dp), thickness = 0.5.dp, color = p.divider)
            row(item)
        }
    }
}

@Composable
private fun WhereToWatch(links: List<StreamLink>, mine: Set<String>, open: (StreamLink) -> Unit) {
    val ctx = LocalContext.current
    SectionHeader(t("Onde assistir"))
    val groups = remember(links, mine) {
        dev.viko.listaanimes.data.repo.streamGroups(links).sortedWith(compareByDescending<dev.viko.listaanimes.data.repo.StreamGroup> { it.site in mine }.thenBy { it.site })
    }
    RowsCard(groups) { g ->
        val l = g.options.first()
        val labels = remember(g) { dev.viko.listaanimes.data.repo.streamLabels(g.options, ::languageLabel) }
        var choosing by remember(g) { mutableStateOf(false) }
        val state = remember(l.site) { dev.viko.listaanimes.ui.components.StreamingApps.state(ctx, l.site) }
        // Ícone: o do app instalado; senão, o que o AniList fornece para o site.
        val appIcon = remember(l.site) {
            dev.viko.listaanimes.ui.components.StreamingApps.installedIcon(ctx, l.site)?.let { d ->
                runCatching { d.toBitmap(96, 96).asImageBitmap() }.getOrNull()
            }
        }
        // Mais de um link no mesmo serviço (dublado e legendado): uma linha só, e o toque pergunta qual.
        Box {
            androidx.compose.material3.DropdownMenu(choosing, { choosing = false }) {
                g.options.forEachIndexed { i, o -> androidx.compose.material3.DropdownMenuItem({ Text(labels[i]) }, onClick = { choosing = false; open(o) }) }
            }
            ExternalAppRow(
            icon = appIcon, iconUrl = l.icon, letter = l.site.take(1),
            name = l.site, detail = if (g.options.size > 1) labels.joinToString(" / ") else listOfNotNull(l.language, l.notes).takeIf { it.isNotEmpty() }?.let { labels[0] },
            action = when (state) {
                dev.viko.listaanimes.ui.components.StreamingApps.State.INSTALLED -> t("Abrir no app")
                dev.viko.listaanimes.ui.components.StreamingApps.State.STORE -> t("Play Store")
                dev.viko.listaanimes.ui.components.StreamingApps.State.WEB -> t("Navegador")
            },
            bold = l.site in mine, onClick = { if (g.options.size > 1) choosing = true else open(l) },
            )
        }
    }
}

/**
 * Conectores que a pessoa cadastrou: "Abrir em <nome>" busca o título no site (ou no app dele, se o Android
 * tiver um app para o endereço).
 */
@Composable
private fun OpenInConnectors(media: Media, connectors: List<dev.viko.listaanimes.domain.Connector>) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val st = LocalSettings.current
    val mine = connectors.filter { it.appliesTo(media, dev.viko.listaanimes.domain.AdultMode.tabOn(st.showAdult, st.hentaiTab)) }
    val cc = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val curation by cc.curation.curation.collectAsStateWithLifecycle(null)
    val account by cc.settings.viewerId.collectAsStateWithLifecycle(null)
    fun imageOf(name: String): java.io.File? {
        val f = curation?.customListCovers?.get(dev.viko.listaanimes.domain.CurationRules.connectorKey(name))?.galleryFile ?: return null
        return account?.let { cc.curation.coverFile(it, f) }?.takeIf { it.exists() }
    }
    if (mine.isEmpty()) return
    val names = remember(media.id) { dev.viko.listaanimes.domain.Connectors.candidates(media.titleRomaji, media.titleEnglish, media.synonyms) }
    if (names.isEmpty()) return
    // Conector procurando agora; o nome que achou em cada um; o que tem o menu "buscar como" aberto.
    var busy by remember { mutableStateOf<String?>(null) }
    val hits = remember(media.id) { androidx.compose.runtime.mutableStateMapOf<String, String>() }
    var menu by remember { mutableStateOf<String?>(null) }
    fun openUrl(u: String) = runCatching {
        ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun open(k: dev.viko.listaanimes.domain.Connector, q: String) = openUrl(k.url(q))
    SectionHeader(t("Buscar em"))
    RowsCard(mine) { k ->
        val own = imageOf(k.name)
        val siteIcon = dev.viko.listaanimes.data.api.rememberSiteIcon(k.template, needed = curation != null && own == null)
        Box {
            ExternalAppRow(
                icon = null, iconUrl = own ?: siteIcon, letter = k.name.take(1).uppercase(),
                name = t("Abrir em {0}", k.name),
                detail = if (busy == k.name) t("Procurando o nome que o site usa…") else t("Busca por \"{0}\"", hits[k.name] ?: names.first()),
                action = dev.viko.listaanimes.domain.Connectors.host(k.template), bold = false,
                onClick = {
                    if (busy == null) scope.launch {
                        busy = k.name
                        val r = dev.viko.listaanimes.data.api.ConnectorSearch.best(k, media.id, names)
                        if (r != null) hits[k.name] = r.query
                        busy = null
                        if (r != null) openUrl(r.url) else open(k, names.first())
                    }
                },
                onLongClick = { menu = k.name },
            )
            androidx.compose.material3.DropdownMenu(expanded = menu == k.name, onDismissRequest = { menu = null }) {
                Text(t("Buscar como"), style = MaterialTheme.typography.labelMedium, color = AppTheme.palette.textTertiary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                names.forEach { q ->
                    androidx.compose.material3.DropdownMenuItem(text = { Text(q, maxLines = 2, overflow = TextOverflow.Ellipsis) }, onClick = { menu = null; open(k, q) })
                }
            }
        }
    }
    Text(
        t("Toque para o app achar o nome que o site usa; segure para escolher o nome."),
        style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textTertiary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
    )
}

/** "Ler no Komikku" etc.: só aparece se algum leitor com extensões estiver instalado. */
@Composable
private fun OpenInReader(media: Media) {
    val ctx = LocalContext.current
    val apps = remember(media.kind) { dev.viko.listaanimes.ui.components.ReaderApps.installed(ctx, media.kind) }
    if (apps.isEmpty()) return
    // Romaji costuma achar mais nas fontes; sem ele, o título que estiver.
    val query = media.titleRomaji ?: media.titleEnglish ?: media.titleNative ?: return
    SectionHeader(if (media.kind == MediaKind.ANIME) t("Assistir em") else t("Ler em"))
    RowsCard(apps) { app ->
        val icon = remember(app.pkg) {
            dev.viko.listaanimes.ui.components.ReaderApps.icon(ctx, app)?.let { d -> runCatching { d.toBitmap(96, 96).asImageBitmap() }.getOrNull() }
        }
        ExternalAppRow(
            icon = icon, iconUrl = null, letter = app.name.take(1),
            name = app.name, detail = t("Busca por \"{0}\"", query), action = t("Abrir no app"), bold = false,
            onClick = { dev.viko.listaanimes.ui.components.ReaderApps.open(ctx, app, media.kind, query) },
        )
    }
}

private fun languageLabel(lang: String): String = when (lang) {
    "Japanese" -> t("Japonês")
    "English" -> t("Inglês")
    "Portuguese" -> t("Português")
    "Spanish" -> t("Espanhol")
    "Korean" -> t("Coreano")
    "Chinese" -> t("Chinês")
    "French" -> t("Francês")
    "German" -> t("Alemão")
    "Italian" -> t("Italiano")
    else -> lang
}

@Composable
fun ReviewRow(r: ReviewEntity, mine: Boolean, guarded: Boolean = false, onClick: () -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (mine) t("Minha review") else (r.userName ?: t("Usuário")), style = MaterialTheme.typography.labelLarge,
                color = if (mine) p.accent else p.text, modifier = Modifier.weight(1f))
            if (mine && r.isPrivate) Text(t("privada  "), style = MaterialTheme.typography.labelSmall, color = p.textTertiary)
            Text("${r.score}", style = Mono.style(13), color = p.textSecondary)
        }
        dev.viko.listaanimes.ui.components.SpoilerText(r.summary, guarded && !mine, MaterialTheme.typography.bodyMedium, p.textSecondary, maxLines = 3)
    }
}


/** Abas de texto da página da obra, com a linha da cor de destaque embaixo da escolhida. */
@Composable
private fun DetailTabs(selected: Int, labels: List<String>, onSelect: (Int) -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                val line by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, label = "aba")
                Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = if (on) p.text else p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(vertical = 12.dp))
                    Box(Modifier.fillMaxWidth(0.6f * line).height(2.dp).background(p.accent, RoundedCornerShape(1.dp)))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
    }
}

/**
 * Quem eu sigo e tem esta obra: resumo no topo (quantos, média e quantos em cada status) e uma linha por pessoa
 * com o status no avatar, o progresso, as revisões, a anotação (tocar mostra) e a nota no sistema dela.
 */
@Composable
private fun FriendsPanel(list: List<dev.viko.listaanimes.data.repo.FriendEntry>, media: Media, mine: ListEntry?, onUser: (Int) -> Unit) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val kind = media.kind
    val scored = list.filter { it.scoreRaw > 0 }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("{0} pessoas", list.size), style = MaterialTheme.typography.titleSmall)
            if (scored.isNotEmpty()) {
                Text("  ·  " + t("média") + " ", style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                ScoreView(scored.map { it.scoreRaw }.average().roundToInt(), null, s.primaryScore, null, ScoreSize.Small)
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            ListStatus.displayOrder.forEach { st ->
                val n = list.count { it.status == st }
                if (n > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                    dev.viko.listaanimes.ui.components.StatusIcon(st, kind, dev.viko.listaanimes.ui.theme.statusColor(st), 16.dp)
                    Text(" $n", style = Mono.style(13), color = p.textSecondary)
                }
            }
        }
    }
    val total = if (kind == MediaKind.ANIME) media.episodes else media.chapters
    list.forEachIndexed { i, f ->
        Row(
            Modifier.fillMaxWidth().clickable { onUser(f.user.id) }.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                dev.viko.listaanimes.ui.components.Avatar(f.user.avatar, 42.dp)
                f.status?.let { st ->
                    Box(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).size(20.dp).clip(RoundedCornerShape(8.dp)).background(p.background), contentAlignment = Alignment.Center) {
                        dev.viko.listaanimes.ui.components.StatusIcon(st, kind, dev.viko.listaanimes.ui.theme.statusColor(st), 16.dp)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(f.user.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val unit = if (kind == MediaKind.ANIME) t("ep.") else t("cap.")
                if (f.progress > 0 && f.status != ListStatus.COMPLETED) Text(
                    if (total != null) "${f.progress}/$total $unit" else "${f.progress} $unit",
                    style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                )
                // Concorda/discorda da minha nota (só quando os dois deram nota).
                when (dev.viko.listaanimes.domain.Compare.agreement(mine?.scoreRaw ?: 0, f.scoreRaw)) {
                    dev.viko.listaanimes.domain.Compare.Agreement.AGREE -> AgreeChip(t("Concorda com você"), androidx.compose.ui.graphics.Color(0xFF4CC75A))
                    dev.viko.listaanimes.domain.Compare.Agreement.DISAGREE -> AgreeChip(t("Discorda de você"), androidx.compose.ui.graphics.Color(0xFFE0605A))
                    else -> {}
                }
                // Anotação à vista, borrada se a pessoa passou do meu ponto e eu ainda não terminei.
                f.notes?.let { n ->
                    dev.viko.listaanimes.ui.components.SpoilerText(
                        n, s.spoilerGuard && dev.viko.listaanimes.ui.components.SpoilerRules.note(mine?.status, mine?.progress ?: 0, f.status, f.progress),
                        MaterialTheme.typography.bodySmall, p.textSecondary, maxLines = 4, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (f.repeat > 0) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 10.dp)) {
                Text("${f.repeat}", style = Mono.style(12), color = p.textSecondary)
                Icon(androidx.compose.material.icons.Icons.Outlined.Repeat, t("Revisões"), tint = p.textSecondary, modifier = Modifier.size(16.dp))
            }
            Box(Modifier.width(44.dp), contentAlignment = Alignment.CenterEnd) {
                if (f.scoreRaw > 0) dev.viko.listaanimes.ui.components.ScoreGlyph(f.scoreRaw, f.system ?: s.primaryScore, null, 15, 20.dp, p.accent)
            }
        }
        if (i < list.lastIndex) Box(Modifier.padding(start = 76.dp).fillMaxWidth().height(1.dp).background(p.divider))
    }
}

/**
 * Números gerais do AniList: quantas pessoas em cada status (barra única com as cores dos status e a legenda)
 * e quantas deram cada nota (colunas que crescem, do vermelho ao verde). As notas aparecem no meu sistema.
 */
@Composable
private fun StatsPanel(stats: dev.viko.listaanimes.data.repo.MediaStats?, error: String?, media: Media, detail: MediaDetail?, onRetry: () -> Unit) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    val kind = media.kind
    if (stats == null) {
        if (error != null) MessageBar(error, t("Tentar de novo"), onRetry)
        else Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { dev.viko.listaanimes.ui.components.CatLoader(size = 40.dp) }
        return
    }
    val nf = java.text.NumberFormat.getIntegerInstance(dev.viko.listaanimes.i18n.I18n.locale)
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val people = stats.statuses.sumOf { it.second }
        if (people > 0) {
            Text(t("Status no AniList"), style = MaterialTheme.typography.titleMedium)
            Text(t("{0} pessoas têm esta obra na lista", nf.format(people)), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
            // Barra única dividida pelos status; cresce ao abrir.
            val grow = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.tween(700)) }
            Row(Modifier.fillMaxWidth().height(12.dp).panel(6.dp)) {
                stats.statuses.forEach { (st, n) ->
                    if (n > 0) Box(Modifier.weight(n.toFloat() * grow.value + 0.0001f).fillMaxHeight().background(dev.viko.listaanimes.ui.theme.statusColor(st)))
                }
                if (grow.value < 1f) Spacer(Modifier.weight(people * (1f - grow.value) + 0.0001f))
            }
            stats.statuses.forEach { (st, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    dev.viko.listaanimes.ui.components.StatusIcon(st, kind, dev.viko.listaanimes.ui.theme.statusColor(st), 18.dp)
                    Text(st.label(kind), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 10.dp).weight(1f))
                    Text(nf.format(n), style = Mono.style(13), color = dev.viko.listaanimes.ui.theme.statusColor(st))
                    Text(" · ${n * 100 / people}%", style = Mono.style(12), color = p.textTertiary, modifier = Modifier.width(56.dp), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }
        val scores = stats.scores
        if (scores.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Notas no AniList"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                detail?.meanScore?.let { Text(t("média {0}%", it), style = Mono.style(13), color = p.textSecondary) }
            }
            val max = scores.maxOf { it.second }.coerceAtLeast(1)
            val grow = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.tween(800)) }
            Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                scores.forEach { (score, n) ->
                    // Do vermelho (nota baixa) ao verde (nota alta), passando pelo amarelo.
                    val f = ((score - 10) / 90f).coerceIn(0f, 1f)
                    val col = if (f < 0.5f) androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.Color(0xFFD9534F), androidx.compose.ui.graphics.Color(0xFFE5C22E), f * 2)
                    else androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.Color(0xFFE5C22E), androidx.compose.ui.graphics.Color(0xFF4CC75A), (f - 0.5f) * 2)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = t("{0}: {1} pessoas", dev.viko.listaanimes.domain.score.Scores.text(score, s.primaryScore), nf.format(n)) },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            Modifier.fillMaxWidth().fillMaxHeight((0.78f * n / max * grow.value).coerceAtLeast(0.04f))
                                .clip(RoundedCornerShape(50)).background(col),
                        )
                        Text(dev.viko.listaanimes.domain.score.Scores.text(score, s.primaryScore), style = Mono.style(10), color = p.textTertiary, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        if (people == 0 && scores.isEmpty()) Text(t("O AniList ainda não tem números desta obra."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
    }
}

/** Abre o menu de compartilhar do Android com o título e o link da obra no AniList. */
private fun shareMedia(ctx: android.content.Context, media: Media, title: String) {
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_SUBJECT, title)
        putExtra(android.content.Intent.EXTRA_TEXT, "$title\n${media.url}")
    }
    runCatching { ctx.startActivity(android.content.Intent.createChooser(send, t("Compartilhar"))) }
}

/** Carregando a obra: o loader do app na cor da capa e o esqueleto da sinopse e de onde assistir. */
@Composable
private fun DetailLoading(tint: androidx.compose.ui.graphics.Color) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        dev.viko.listaanimes.ui.components.CatLoader(size = 44.dp, tint = tint)
        Spacer(Modifier.height(18.dp))
        dev.viko.listaanimes.ui.components.SkeletonBox(null, 12.dp)
        Spacer(Modifier.height(8.dp))
        dev.viko.listaanimes.ui.components.SkeletonBox(null, 12.dp, Modifier.padding(end = 28.dp))
        Spacer(Modifier.height(8.dp))
        dev.viko.listaanimes.ui.components.SkeletonBox(null, 12.dp, Modifier.padding(end = 90.dp))
        Spacer(Modifier.height(18.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(3) { dev.viko.listaanimes.ui.components.SkeletonBox(96.dp, 34.dp, radius = 17.dp) }
        }
    }
}

@Composable
private fun AgreeChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text, style = MaterialTheme.typography.labelSmall, color = color,
        modifier = Modifier.padding(top = 3.dp).clip(RoundedCornerShape(6.dp)).background(color.copy(alpha = 0.14f)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

/**
 * Ordem da franquia numa folha: numerada na ordem de lançamento, com o que já está na minha lista marcado.
 * "Com extras" mostra filmes, OVAs e especiais (histórias paralelas) entre as temporadas.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun FranchiseSheet(vm: DetailViewModel, media: Media, onOpen: (Int) -> Unit, onDismiss: () -> Unit) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val items by vm.franchise.collectAsStateWithLifecycle()
    val error by vm.franchiseError.collectAsStateWithLifecycle()
    val mine by remember(media.kind) { c.lists.observe(media.kind) }.collectAsStateWithLifecycle(emptyList())
    val byId = remember(mine) { mine.associate { it.entry.mediaId to it.entry } }
    var extras by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = p.background) {
        Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (media.kind == MediaKind.ANIME) t("Ordem para assistir") else t("Ordem para ler"), style = MaterialTheme.typography.titleLarge)
                    items?.let { all ->
                        val main = all.filter { it.main }
                        val done = main.count { byId[it.media.id]?.status == ListStatus.COMPLETED }
                        Text(t("{0} de {1} da linha principal concluídas", done, main.size), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                }
                androidx.compose.material3.FilterChip(extras, { extras = !extras }, label = { Text(t("Com extras")) })
            }
            Spacer(Modifier.height(8.dp))
            val list = items
            when {
                list == null && error != null -> MessageBar(error!!, t("Tentar de novo")) { vm.loadFranchise(media) }
                list == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { dev.viko.listaanimes.ui.components.CatLoader(size = 40.dp) }
                else -> {
                    val shown = list.filter { extras || it.main }
                    val number = remember(list) { list.filter { it.main }.mapIndexed { i, x -> x.media.id to i + 1 }.toMap() }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
                        items(shown, key = { it.media.id }) { it ->
                            val m = it.media
                            val e = byId[m.id]
                            val here = m.id == media.id
                            Row(
                                Modifier.fillMaxWidth().background(if (here) p.accent.copy(alpha = 0.10f) else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable { if (!here) onOpen(m.id) }.padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.width(28.dp)) {
                                    if (it.main) Text("${number[m.id]}", style = Mono.style(14, FontWeight.SemiBold), color = if (here) p.accent else p.textSecondary)
                                    else Text("+", style = Mono.style(14), color = p.textTertiary)
                                }
                                AsyncImage(m.coverMedium ?: m.coverLarge, null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(42.dp, 60.dp).panel(6.dp)
                                        .then(if (e?.status == ListStatus.COMPLETED) Modifier.graphicsLayer { alpha = 0.55f } else Modifier))
                                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                    Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        color = if (it.main) p.text else p.textSecondary)
                                    Text(listOfNotNull(m.format?.let { f -> Labels.format(f) }, m.startYear?.toString()).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
                                }
                                e?.let { en -> dev.viko.listaanimes.ui.components.StatusIcon(en.status, m.kind, dev.viko.listaanimes.ui.theme.statusColor(en.status), 20.dp) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Botão da ordem da franquia: uma tevezinha (ou livro, no mangá) na cor de destaque, com a antena balançando
 * de leve, e o texto do que ele faz. Fica logo abaixo do título "Relações".
 */
@Composable
private fun WatchOrderButton(kind: MediaKind, onClick: () -> Unit) {
    val p = AppTheme.palette
    val anime = kind == MediaKind.ANIME
    val calm = dev.viko.listaanimes.ui.theme.A11y.reduceMotion
    val wobble = if (calm) 0f else {
        val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "tv")
        inf.animateFloat(
            initialValue = -6f, targetValue = 6f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1400, easing = androidx.compose.animation.core.FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "antena",
        ).value
    }
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(p.accent.copy(alpha = 0.22f), p.accent.copy(alpha = 0.06f))))
            .pressable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)).background(p.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (anime) androidx.compose.material.icons.Icons.Outlined.LiveTv else androidx.compose.material.icons.Icons.AutoMirrored.Outlined.MenuBook,
                null, tint = p.background, modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = wobble; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) },
            )
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(if (anime) t("Ordem para assistir") else t("Ordem para ler"), style = MaterialTheme.typography.titleMedium)
            Text(
                if (anime) t("Temporadas, filmes e OVAs na ordem certa, com o que você já viu marcado.") else t("Volumes, spin-offs e extras na ordem certa, com o que você já leu marcado."),
                style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(androidx.compose.material.icons.Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = p.accent)
    }
}
