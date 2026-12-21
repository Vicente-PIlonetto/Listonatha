package dev.viko.listaanimes.ui.screens

import androidx.compose.animation.core.animateFloat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.RecapResult
import dev.viko.listaanimes.domain.Media
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.border
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.recap.Certainty
import dev.viko.listaanimes.domain.recap.KindRecap
import dev.viko.listaanimes.domain.recap.RecapPeriod
import dev.viko.listaanimes.domain.recap.RecapTitle
import dev.viko.listaanimes.domain.score.ScoreBuckets
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.components.reducedMotion
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

sealed interface RecapState {
    /** [fetched] = atividades do histórico baixadas até agora. */
    data class Loading(val fetched: Int) : RecapState
    data class Failed(val message: String) : RecapState
    data object NoAccount : RecapState
    data class Ready(val data: RecapResult, val refreshing: Boolean = false, val refreshError: String? = null) : RecapState
}

class RecapViewModel(private val c: AppContainer, val year: Int) : ViewModel() {
    val state = MutableStateFlow<RecapState>(RecapState.Loading(0))
    /** Páginas que já animaram: voltar a elas mostra os números prontos. */
    val played = mutableSetOf<Int>()
    private var job: Job? = null

    init {
        load(refresh = false)
        // Trocou de conta: cancela a busca e limpa o que está na tela antes de carregar a outra.
        viewModelScope.launch {
            c.settings.viewerId.distinctUntilChanged().drop(1).collect {
                job?.cancel(); played.clear(); state.value = RecapState.Loading(0); load(refresh = false)
            }
        }
    }

    /** Primeiro mostra o que já está guardado; depois busca o que falta do histórico. */
    fun load(refresh: Boolean) {
        job?.cancel()
        job = viewModelScope.launch {
            val before = state.value
            try {
                if (before is RecapState.Ready) state.value = before.copy(refreshing = true, refreshError = null)
                else {
                    val cached = c.recap.load(year, refresh = false)
                    if (cached == null) { state.value = RecapState.NoAccount; return@launch }
                    // Ano fechado com histórico completo: nada muda mais. Ano aberto: mostra o guardado e atualiza por trás, sempre.
                    if (!refresh && cached.historyComplete) {
                        state.value = RecapState.Ready(cached, refreshing = RecapPeriod.isOpen(year, LocalDate.now()))
                        if (!RecapPeriod.isOpen(year, LocalDate.now())) return@launch
                    } else state.value = RecapState.Loading(0)
                }
                val fresh = c.recap.load(year, refresh = true) { n ->
                    if (state.value is RecapState.Loading) state.value = RecapState.Loading(n)
                }
                state.value = if (fresh == null) RecapState.NoAccount else RecapState.Ready(fresh)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val cur = state.value
                // Com dados na tela, o erro não apaga nada: aparece como aviso e dá para tentar de novo.
                val shown = (cur as? RecapState.Ready)?.data ?: runCatching { c.recap.load(year, refresh = false) }.getOrNull()
                state.value = if (shown != null) RecapState.Ready(shown, refreshError = e.toUserMessage())
                else RecapState.Failed(e.toUserMessage())
            }
        }
    }
}

private enum class RecapPage { OPENING, COMPLETED, UNITS, TIME, BEST, GENRES, MONTH, LONGEST, SCORES, SUMMARY }

/** Retrospectiva do ano: uma página por destaque, navegação manual, progresso no topo e atalho para o resumo. */
@Composable
fun RecapScreen(nav: Nav, year: Int) {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    val account by c.settings.viewerId.collectAsStateWithLifecycle(null)
    val vm = appViewModel(key = "recap-$year") { RecapViewModel(it, year) }
    val state by vm.state.collectAsStateWithLifecycle()
    val p = AppTheme.palette
    // O fundo é pintado pela página atual (e mistura as cores durante o arrasto); fora das páginas, o fundo de sempre.
    var backdrop by remember { mutableStateOf<(androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit)?>(null) }
    val ready = state is RecapState.Ready
    LaunchedEffect(ready) { if (!ready) backdrop = null }
    Column(
        Modifier.fillMaxSize().drawBehind { backdrop?.invoke(this) ?: drawRect(p.background) }
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        when (val st = state) {
            is RecapState.Loading -> RecapMessage(nav, year) {
                Text(t("Montando sua retrospectiva…"), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(Modifier.width(200.dp), color = p.accent)
                if (st.fetched > 0) Text(
                    t("{0} atividades do histórico lidas", st.fetched), style = Mono.style(13), color = p.textSecondary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            is RecapState.Failed -> RecapMessage(nav, year) {
                Text(st.message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                TextButton(onClick = { vm.load(refresh = true) }) { Text(t("Tentar de novo")) }
            }
            RecapState.NoAccount -> RecapMessage(nav, year) {
                Text(t("Entre com sua conta do AniList para ver a retrospectiva."), textAlign = TextAlign.Center)
            }
            // A conta mudou e o ViewModel ainda não trocou: não mostra dados de outra pessoa nem por um quadro.
            is RecapState.Ready -> if (account != st.data.accountId) RecapMessage(nav, year) {
                LinearProgressIndicator(Modifier.width(200.dp), color = p.accent)
            } else RecapPager(nav, vm, st) { backdrop = it }
        }
    }
}

@Composable
private fun RecapMessage(nav: Nav, year: Int, content: @Composable () -> Unit) {
    RecapTopBar(nav, year, null)
    Column(
        Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun RecapTopBar(nav: Nav, year: Int, extra: (@Composable () -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = nav::back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar")) }
        Text(t("Retrospectiva {0}", year), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        extra?.invoke()
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.RecapPager(
    nav: Nav, vm: RecapViewModel, st: RecapState.Ready,
    onBackdrop: ((androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit)?) -> Unit,
) {
    val data = st.data
    val recap = data.recap
    val pages = if (recap.isEmpty) listOf(RecapPage.OPENING) else RecapPage.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val still = remember { reducedMotion(ctx) }
    fun go(i: Int) = scope.launch { if (still) pager.scrollToPage(i) else pager.animateScrollToPage(i) }
    BackHandler(enabled = pager.currentPage > 0) { go(pager.currentPage - 1) }
    // Fundo: gradiente da página, misturado com a vizinha enquanto arrasta, e formas grandes que andam com o arrasto.
    // Fundo fluido: as formas andam sozinhas o tempo todo (o tempo é lido só no desenho, sem recompor a tela).
    val clock = androidx.compose.animation.core.rememberInfiniteTransition(label = "recap-fluid")
    val time = clock.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(11000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "recap-time",
    )
    androidx.compose.runtime.DisposableEffect(pager, pages) {
        onBackdrop { drawRecapBackdrop(pages.map { lookOf(it) }, pager.currentPage + pager.currentPageOffsetFraction, if (still) 0f else time.value) }
        onDispose { onBackdrop(null) }
    }
    RecapColors(lookOf(pages[pager.currentPage])) {
    val p = AppTheme.palette

    val open = RecapPeriod.isOpen(vm.year, LocalDate.now())
    RecapTopBar(nav, vm.year) {
        if (pages.size > 1 && pager.currentPage < pages.lastIndex) TextButton(onClick = { go(pages.lastIndex) }) { Text(t("Pular para o resumo")) }
    }
    if (pages.size > 1) ProgressSegments(pages.size, pager.currentPage, pager.currentPageOffsetFraction)
    if (st.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), color = p.accent)
    st.refreshError?.let { dev.viko.listaanimes.ui.components.MessageBar(it, t("Tentar de novo")) { vm.load(refresh = true) } }

    Box(Modifier.weight(1f).fillMaxWidth()) {
    // As capas do seu ano passando atrás, em colunas inclinadas.
    CoverDrift(data.covers, still, Modifier.fillMaxSize())
    HorizontalPager(pager, Modifier.fillMaxSize(), key = { pages[it].name }) { i ->
        val page = pages[i]
        // Anima só na primeira vez que a página aparece, e só se o sistema não pediu menos movimento.
        val animate = !still && i !in vm.played
        LaunchedEffect(pager.settledPage == i) { if (pager.settledPage == i) vm.played += i }
        // Entrada: a página sobe e aparece na primeira vez que fica parada na tela.
        val rise = remember { Animatable(if (animate) 0f else 1f) }
        LaunchedEffect(pager.settledPage == i) {
            if (pager.settledPage == i && rise.value < 1f) rise.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }
        RecapColors(lookOf(page)) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(LocalPageViewport provides maxHeight) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 12.dp)
                .graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 48.dp.toPx() },
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val active = pager.settledPage == i
            when (page) {
                RecapPage.OPENING -> Opening(data, open)
                RecapPage.COMPLETED -> Completed(recap.anime, recap.manga, active && animate, active)
                RecapPage.UNITS -> Units(recap.anime, recap.manga, active && animate, active)
                RecapPage.TIME -> TimeWatched(recap.anime, active && animate, active)
                RecapPage.BEST -> Best(nav, recap.anime.topRated, recap.manga.topRated, data.media)
                RecapPage.GENRES -> Genres(recap.genres, active && animate, active)
                RecapPage.MONTH -> Months(recap.completionsByMonth, recap.busiestMonths.value.orEmpty(), active && animate, active)
                RecapPage.LONGEST -> Longest(nav, recap.anime, recap.manga, data.media)
                RecapPage.SCORES -> ScoresPage(recap.anime, recap.manga, active && animate, active)
                RecapPage.SUMMARY -> Summary(nav, vm.year, data)
            }
        }
        }
        }
        }
    }
    }
    if (pages.size > 1) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { go(pager.currentPage - 1) }, enabled = pager.currentPage > 0) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, t("Anterior"))
        }
        Text(
            "${pager.currentPage + 1} / ${pages.size}", style = Mono.style(13), color = p.textSecondary,
            textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { go(pager.currentPage + 1) }, enabled = pager.currentPage < pages.lastIndex) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, t("Próximo"))
        }
    }
    }
}

// ---------------- Visual ----------------

/** Cores de uma página: fundo forte em gradiente e uma cor de destaque. Todas escuras, com texto claro. */
internal data class RecapLook(val top: Color, val bottom: Color, val pop: Color)

/** Cores da página atual, para os blocos usarem variações do mesmo tom em vez de cores soltas. */
internal val LocalRecapLook = androidx.compose.runtime.staticCompositionLocalOf<RecapLook?> { null }

/**
 * Tom do bloco dentro da paleta da página: a cor de destaque vira o meio-termo entre o fundo e o destaque; as
 * cores do Metro viram variações do fundo da página (mais clara, mais quente com o destaque, mais funda).
 */
internal fun RecapLook.tone(color: Color, order: Int, accent: Color): Color {
    if (color == accent) return androidx.compose.ui.graphics.lerp(bottom, pop, 0.45f)
    if (color !in Metro.cycle) return color
    val variants = listOf(
        androidx.compose.ui.graphics.lerp(bottom, Color.White, 0.12f),
        androidx.compose.ui.graphics.lerp(bottom, pop, 0.25f),
        androidx.compose.ui.graphics.lerp(top, bottom, 0.55f),
        androidx.compose.ui.graphics.lerp(bottom, pop, 0.12f).let { androidx.compose.ui.graphics.lerp(it, Color.Black, 0.15f) },
    )
    return variants[order % variants.size]
}

private fun lookOf(page: RecapPage): RecapLook = when (page) {
    RecapPage.OPENING -> RecapLook(Color(0xFF1A0F33), Color(0xFF4B1F78), Color(0xFFFFC85A))
    RecapPage.COMPLETED -> RecapLook(Color(0xFF0B2E24), Color(0xFF1C7A52), Color(0xFFC8FF6A))
    RecapPage.UNITS -> RecapLook(Color(0xFF330A1B), Color(0xFFB02349), Color(0xFFFFD0DC))
    RecapPage.TIME -> RecapLook(Color(0xFF0A1F3D), Color(0xFF1D57A6), Color(0xFF7FE6FF))
    RecapPage.BEST -> RecapLook(Color(0xFF2A1400), Color(0xFFB8590A), Color(0xFFFFEFA3))
    RecapPage.GENRES -> RecapLook(Color(0xFF14012F), Color(0xFF6A2AD6), Color(0xFFFF9BE5))
    RecapPage.MONTH -> RecapLook(Color(0xFF002E2A), Color(0xFF008577), Color(0xFFFFE066))
    RecapPage.LONGEST -> RecapLook(Color(0xFF2B0909), Color(0xFF8C1C1C), Color(0xFFFFB48A))
    RecapPage.SCORES -> RecapLook(Color(0xFF101014), Color(0xFF34343F), Color(0xFFB9F5D0))
    RecapPage.SUMMARY -> RecapLook(Color(0xFF1A0F33), Color(0xFF7A1F5C), Color(0xFFFFC85A))
}

/** Troca a paleta do app pela da página, para todas as peças (barras, cartões, botões) seguirem a cor. */
@Composable
private fun RecapColors(look: RecapLook, content: @Composable () -> Unit) {
    val ink = Color.White
    val palette = dev.viko.listaanimes.ui.theme.Palette(
        accent = look.pop, text = ink, textSecondary = ink.copy(alpha = 0.78f), textTertiary = ink.copy(alpha = 0.55f),
        divider = ink.copy(alpha = 0.18f), surfaceAlt = ink.copy(alpha = 0.12f), background = look.top,
    )
    val scheme = MaterialTheme.colorScheme.copy(
        primary = look.pop, onPrimary = look.top, onSurface = ink, onSurfaceVariant = ink.copy(alpha = 0.78f),
        onBackground = ink, surface = look.top, background = look.top, surfaceVariant = ink.copy(alpha = 0.12f),
    )
    androidx.compose.runtime.CompositionLocalProvider(
        LocalRecapLook provides look,
        dev.viko.listaanimes.ui.theme.LocalPalette provides palette,
        androidx.compose.material3.LocalContentColor provides ink,
    ) { MaterialTheme(colorScheme = scheme, typography = MaterialTheme.typography, content = content) }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRecapBackdrop(looks: List<RecapLook>, pos: Float, time: Float) {
    val i = pos.toInt().coerceIn(0, looks.lastIndex)
    val f = (pos - i).coerceIn(0f, 1f)
    val a = looks[i]
    val b = looks[(i + 1).coerceAtMost(looks.lastIndex)]
    val top = androidx.compose.ui.graphics.lerp(a.top, b.top, f)
    val bottom = androidx.compose.ui.graphics.lerp(a.bottom, b.bottom, f)
    val pop = androidx.compose.ui.graphics.lerp(a.pop, b.pop, f)
    // Base quase preta: a cor da página fica nas manchas que se mexem.
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(
        androidx.compose.ui.graphics.lerp(top, Color.Black, 0.55f), androidx.compose.ui.graphics.lerp(bottom, Color.Black, 0.7f),
    )))
    // Sem anéis nem formas duras: só manchas de cor que se misturam (como um gradiente de malha) e andam devagar,
    // cada uma num ponto da tela e num ritmo diferente. Duas cores extras saem do tom da página.
    val w = size.width; val h = size.height
    val phase = pos * 1.3f
    val warm = androidx.compose.ui.graphics.lerp(pop, Color(0xFFFF5E7E), 0.55f)
    val cool = androidx.compose.ui.graphics.lerp(bottom, Color(0xFF3AA0FF), 0.5f)
    val deep = androidx.compose.ui.graphics.lerp(top, Color(0xFF8A3FFC), 0.45f)
    fun blob(color: Color, r: Float, cx: Float, cy: Float) = drawCircle(
        androidx.compose.ui.graphics.Brush.radialGradient(
            0f to color, 0.45f to color.copy(alpha = color.alpha * 0.55f), 1f to color.copy(alpha = 0f),
            center = androidx.compose.ui.geometry.Offset(cx, cy), radius = r,
        ),
        radius = r, center = androidx.compose.ui.geometry.Offset(cx, cy),
    )
    fun sin(x: Float) = kotlin.math.sin(x)
    fun cos(x: Float) = kotlin.math.cos(x)
    blob(deep.copy(alpha = 0.7f), w * 1.0f, w * (0.15f + 0.20f * sin(time + phase)), h * (0.20f + 0.10f * cos(time * 2)))
    blob(cool.copy(alpha = 0.6f), w * 0.95f, w * (0.90f + 0.18f * cos(time * 2 + phase)), h * (0.45f + 0.12f * sin(time)))
    blob(warm.copy(alpha = 0.55f), w * 0.80f, w * (0.25f + 0.25f * cos(time + 2f)), h * (0.80f + 0.08f * sin(time * 3 + phase)))
    blob(pop.copy(alpha = 0.45f), w * 0.65f, w * (0.75f + 0.20f * sin(time * 3 + 1f)), h * (0.10f + 0.10f * cos(time + phase)))
    blob(Color.White.copy(alpha = 0.08f), w * 0.45f, w * (0.5f + 0.35f * sin(time * 2 + 4f)), h * (0.55f + 0.25f * cos(time * 3)))
    // Escurece de leve embaixo, para o texto e os botões continuarem legíveis.
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.35f)))
}

private val Display = dev.viko.listaanimes.ui.components.Wordmark

/**
 * Fundo de capas: três colunas inclinadas que sobem e descem devagar, em sentidos alternados, bem apagadas
 * para o texto continuar legível. Sem capas (ou com menos movimento), as colunas ficam paradas.
 */
@Composable
private fun CoverDrift(covers: List<String>, still: Boolean, modifier: Modifier = Modifier) {
    if (covers.size < 3) return
    val clock = androidx.compose.animation.core.rememberInfiniteTransition(label = "drift")
    val t = clock.animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(40000, easing = androidx.compose.animation.core.LinearEasing)),
        label = "drift-t",
    )
    val columns = remember(covers) { (0 until 3).map { c -> List(10) { i -> covers[(c * 7 + i * 3) % covers.size] } } }
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.clipToBounds()) {
        val colW = maxWidth / 2.6f
        val cardH = colW * 1.45f
        val strip = with(density) { ((cardH + 10.dp) * 5).toPx() }
        Row(
            Modifier.fillMaxSize().graphicsLayer { rotationZ = -14f; scaleX = 1.5f; scaleY = 1.5f; alpha = 0.22f },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        ) {
            columns.forEachIndexed { c, list ->
                Column(
                    Modifier.width(colW).graphicsLayer {
                        val dir = if (c % 2 == 0) -1f else 1f
                        translationY = if (still) 0f else dir * strip * ((t.value + c * 0.33f) % 1f) - strip / 2f
                    },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    list.forEach { u ->
                        coil3.compose.AsyncImage(
                            u, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(cardH).clip(RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSegments(count: Int, current: Int, offset: Float) {
    val p = AppTheme.palette
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
            .semantics { contentDescription = t("Página {0} de {1}", current + 1, count) },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(count) { i ->
            val fill = ((current + offset) - i + 1).coerceIn(0f, 1f)
            Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(p.surfaceAlt)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fill).background(p.accent))
            }
        }
    }
}

// ---------------- Peças ----------------

/** Número que sobe até [target] uma vez; com [animate] falso aparece pronto. */
/**
 * Blocos no estilo Metro: retângulos retos, cor chapada, número grande e fino no alto e o rótulo em minúsculas
 * embaixo. Toda a retrospectiva é montada com eles, como um mosaico.
 */
internal object Metro {
    val cobalt = Color(0xFF0050EF); val emerald = Color(0xFF008A00); val crimson = Color(0xFFA20025)
    val violet = Color(0xFF6A00FF); val teal = Color(0xFF00ABA9); val orange = Color(0xFFFA6800)
    val magenta = Color(0xFFD80073); val mauve = Color(0xFF76608A); val steel = Color(0xFF647687)
    val olive = Color(0xFF6D8764); val cyan = Color(0xFF1BA1E2); val brown = Color(0xFF825A2C)
    val cycle = listOf(cobalt, crimson, emerald, violet, orange, teal, magenta, mauve, cyan, olive, steel, brown)
    val gap = 6.dp
    val shape = RoundedCornerShape(0.dp)
    fun number(size: Int) = androidx.compose.ui.text.TextStyle(fontSize = size.sp, lineHeight = (size * 1.05f).sp, fontWeight = FontWeight.Light, letterSpacing = (-1).sp)
}

/** Altura visível da página, para o mosaico esticar até o fim da tela. */
private val LocalPageViewport = androidx.compose.runtime.compositionLocalOf { 0.dp }

/**
 * Um bloco do mosaico, vivo como o cartão que abre a retrospectiva: base escura semitransparente (o fundo passa
 * por trás) com manchas de luz da cor do bloco nadando dentro dele, cada bloco no seu ritmo. Entra com um giro
 * curto no eixo, um pouco depois do anterior. Com menos movimento, fica parado.
 */
@Composable
private fun MetroTile(
    label: String, color: Color, modifier: Modifier = Modifier, order: Int = 0, onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val still = remember { dev.viko.listaanimes.ui.components.reducedMotion(ctx) }
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (!still) { kotlinx.coroutines.delay(70L * order); shown.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) } }
    val clock = androidx.compose.animation.core.rememberInfiniteTransition(label = "tile")
    val time = clock.animateFloat(
        0f, (2 * Math.PI).toFloat(),
        androidx.compose.animation.core.infiniteRepeatable(tween(6000 + 700 * (order % 5), easing = androidx.compose.animation.core.LinearEasing)),
        label = "tile-t",
    )
    // Tudo no tom da página: o bloco usa uma variação do fundo e o segundo brilho é o destaque da página.
    val look = LocalRecapLook.current
    val accentNow = AppTheme.palette.accent
    val color = look?.tone(color, order, accentNow) ?: color
    val second = look?.pop ?: Metro.cycle[(Metro.cycle.indexOf(color).coerceAtLeast(0) + 3) % Metro.cycle.size]
    val phase = order * 1.7f
    // As silhuetas da gata do loader deslizando na diagonal, como no site (fraquinhas, por cima da luz).
    val dens = androidx.compose.ui.platform.LocalDensity.current
    val cat = androidx.compose.ui.graphics.ImageBitmap.imageResource(dev.viko.listaanimes.R.drawable.loader_cat_open)
    val cell = with(dens) { 56.dp.toPx() }
    val pattern = remember(cat, cell) { dev.viko.listaanimes.ui.components.silhouettePattern(cat, cell, cell * 0.42f, Color.White) }
    val patternBrush = remember(pattern) {
        androidx.compose.ui.graphics.ShaderBrush(androidx.compose.ui.graphics.ImageShader(pattern, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated))
    }
    val slide = clock.animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(5800, easing = androidx.compose.animation.core.LinearEasing)), label = "tile-cats",
    )
    Column(
        modifier.graphicsLayer { alpha = shown.value; rotationX = (1f - shown.value) * -70f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f); cameraDistance = 12f * density }
            .clip(Metro.shape)
            .drawBehind {
                val tt = if (still) 0.8f + phase else time.value + phase
                val w = size.width; val h = size.height; val r = maxOf(w, h)
                // Base escura em degradê (não chapada): mais fechada embaixo à direita.
                drawRect(androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.62f)),
                    start = androidx.compose.ui.geometry.Offset.Zero, end = androidx.compose.ui.geometry.Offset(w, h),
                ))
                fun blob(col: Color, radius: Float, x: Float, y: Float) = drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        0f to col, 0.5f to col.copy(alpha = col.alpha * 0.4f), 1f to col.copy(alpha = 0f),
                        center = androidx.compose.ui.geometry.Offset(x, y), radius = radius,
                    ), radius, androidx.compose.ui.geometry.Offset(x, y),
                )
                // Luz em dois tons da cor do bloco (um mais claro, um mais fundo), um toque de outra cor e um brilho.
                val light = androidx.compose.ui.graphics.lerp(color, Color.White, 0.25f)
                val deep = androidx.compose.ui.graphics.lerp(color, Color.Black, 0.35f)
                blob(deep.copy(alpha = 0.55f), r * 0.95f, w * (0.5f + 0.40f * kotlin.math.cos(tt * 0.5f + 2f)), h * (0.5f + 0.40f * kotlin.math.sin(tt)))
                blob(light.copy(alpha = 0.45f), r * 0.7f, w * (0.5f + 0.45f * kotlin.math.sin(tt)), h * (0.5f + 0.45f * kotlin.math.cos(tt * 2)))
                blob(second.copy(alpha = 0.2f), r * 0.6f, w * (0.5f + 0.45f * kotlin.math.cos(tt + 1.4f)), h * (0.5f + 0.5f * kotlin.math.sin(tt * 3 + 0.5f)))
                blob(Color.White.copy(alpha = 0.09f), r * 0.4f, w * (0.5f - 0.4f * kotlin.math.sin(tt * 2 + 2.2f)), h * (0.5f + 0.4f * kotlin.math.cos(tt + 3f)))
                // Gatas: o desenho repetido escorrega uma célula inteira por volta, então emenda sem pulo.
                val period = pattern.width.toFloat()
                val d = if (still) 0f else slide.value * period
                translate(d - period, d - period) {
                    drawRect(patternBrush, size = androidx.compose.ui.geometry.Size(w + period * 2, h + period * 2), alpha = 0.07f)
                }
                // Véu embaixo, para o rótulo ficar sempre legível.
                drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.35f)))
            }
            .border(1.dp, Color.White.copy(alpha = 0.08f), Metro.shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f, fill = false)) { content() }
        Text(label.lowercase(I18n.locale), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Normal), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Bloco com só um número (ou um traço quando o dado não existe). */
@Composable
private fun MetroNumber(label: String, value: Int?, color: Color, animate: Boolean, modifier: Modifier = Modifier, order: Int = 0, size: Int = 56) {
    MetroTile(label, color, modifier, order) {
        if (value == null) Text("–", style = Metro.number(size), color = Color.White.copy(alpha = 0.7f))
        else CountUp(value, animate, Metro.number(size), Color.White)
    }
}

/** Altura proporcional à tela (usada no resumo, que rola). */
@Composable
private fun screenH(fraction: Float): androidx.compose.ui.unit.Dp = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * fraction).dp

/** Fileira de altura fixa (resumo). */
@Composable
private fun MetroRow(height: androidx.compose.ui.unit.Dp, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(Metro.gap), content = content)
}

/** Fileira dentro de um [MetroFill]: divide a altura com as outras pelo peso. */
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.MetroBand(weight: Float, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().weight(weight), horizontalArrangement = Arrangement.spacedBy(Metro.gap), content = content)
}

/**
 * Mosaico que ocupa o resto da página: mede onde começa e estica até o fim da tela, deixando [reserve] para o
 * que vem embaixo. Se a tela for baixa demais, fica com [minHeight] e a página rola.
 */
@Composable
private fun MetroFill(minHeight: androidx.compose.ui.unit.Dp = 220.dp, reserve: androidx.compose.ui.unit.Dp = 0.dp, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val viewport = LocalPageViewport.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    var top by remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.unit.Dp?>(null) }
    val h = top?.let { (viewport - it - reserve - 16.dp).coerceAtLeast(minHeight) } ?: minHeight
    Column(
        Modifier.fillMaxWidth().height(h).onGloballyPositioned { top = with(density) { it.positionInParent().y.toDp() } },
        verticalArrangement = Arrangement.spacedBy(Metro.gap), content = content,
    )
}

@Composable
private fun CountUp(target: Int, animate: Boolean, style: androidx.compose.ui.text.TextStyle = Mono.style(60, FontWeight.Bold), color: Color = AppTheme.palette.accent) {
    val v = remember(target) { Animatable(if (animate) 0f else target.toFloat()) }
    LaunchedEffect(target, animate) {
        if (animate) v.animateTo(target.toFloat(), tween(900, easing = FastOutSlowInEasing)) else v.snapTo(target.toFloat())
    }
    Text(number(v.value.roundToInt()), style = style, color = color, maxLines = 1)
}

/** Barra que cresce até [fraction] ao entrar na página. */
@Composable
private fun GrowBar(fraction: Float, animate: Boolean, active: Boolean, highlight: Boolean = true, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    val target = if (active || !animate) fraction else 0f
    val f by animateFloatAsState(target, if (animate) tween(700, easing = FastOutSlowInEasing) else tween(0), label = "barra")
    Box(modifier.background(p.surfaceAlt)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f)).background(if (highlight) p.accent else p.textTertiary))
    }
}

private fun number(n: Int) = java.text.NumberFormat.getIntegerInstance(I18n.locale).format(n)

@Composable
private fun Heading(title: String, subtitle: String? = null) {
    Spacer(Modifier.height(12.dp))
    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 36.sp, lineHeight = 40.sp))
    subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.palette.textSecondary) }
}

@Composable
private fun Unavailable(reason: String) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.40f)).padding(14.dp)) {
        Text(t("Indisponível"), style = MaterialTheme.typography.titleMedium)
        Text(reason, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
    }
}

@Composable
private fun EstimateTag() {
    val p = AppTheme.palette
    Text(
        t("estimativa"), style = MaterialTheme.typography.labelMedium, color = p.accent,
        modifier = Modifier.background(p.accent.copy(alpha = 0.2f)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun KindNumber(label: String, value: Int?, animate: Boolean, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).padding(16.dp)) {
        if (value == null) Text("–", style = Mono.style(48, FontWeight.SemiBold), color = p.textTertiary)
        else CountUp(value, animate)
        Text(label, style = MaterialTheme.typography.labelLarge, color = p.textSecondary)
    }
}

fun recapDate(d: LocalDate): String = d.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT).withLocale(I18n.locale))

private fun monthName(m: Int, short: Boolean = false): String =
    java.time.Month.of(m).getDisplayName(if (short) java.time.format.TextStyle.SHORT_STANDALONE else java.time.format.TextStyle.FULL_STANDALONE, I18n.locale)
        .replaceFirstChar { it.titlecase(I18n.locale) }

// ---------------- Páginas ----------------

@Composable
private fun Opening(data: RecapResult, open: Boolean) {
    val p = AppTheme.palette
    val r = data.recap
    Spacer(Modifier.height(24.dp))
    Text(
        "${r.year}", color = p.accent,
        style = MaterialTheme.typography.displayLarge.copy(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 112.sp, lineHeight = 108.sp),
    )
    Text(t("Seu {0} no Listonatha", r.year), style = MaterialTheme.typography.displaySmall.copy(fontFamily = Display, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 38.sp))
    Text(
        if (open) t("Dados até {0}", recapDate(data.dataUntil)) else t("1º de janeiro a 31 de dezembro de {0}", r.year),
        style = MaterialTheme.typography.bodyLarge, color = p.textSecondary,
    )
    if (r.isEmpty) {
        Text(t("Nenhuma obra terminada e nenhum episódio ou capítulo registrado neste ano ainda."), style = MaterialTheme.typography.bodyLarge)
    } else {
        Text(t("Deslize ou use as setas para ver cada destaque."), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
    }
    // O que ficou de fora, para a pessoa poder corrigir as datas na lista.
    if (r.partialDates.isNotEmpty()) Text(
        t("{0} obras terminadas em {1} têm data incompleta e ficaram fora dos totais.", r.partialDates.size, r.year),
        style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
    )
    if (r.undated > 0) Text(
        t("{0} obras completas não têm data de término e não entram em nenhum ano.", r.undated),
        style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
    )
}

@Composable
private fun Completed(anime: KindRecap, manga: KindRecap, animate: Boolean, active: Boolean) {
    val accent = AppTheme.palette.accent
    Heading(t("Obras concluídas"), t("Com data de término no ano"))
    MetroFill {
        MetroBand(1.2f) { MetroNumber(t("No total"), anime.completed + manga.completed, accent, animate, Modifier.weight(1f).fillMaxHeight(), 0, 96) }
        MetroBand(1f) {
            MetroNumber(t("Animes"), anime.completed, Metro.cobalt, animate, Modifier.weight(1f).fillMaxHeight(), 1)
            MetroNumber(t("Mangás"), manga.completed, Metro.crimson, animate, Modifier.weight(1f).fillMaxHeight(), 2)
        }
    }
}

@Composable
private fun Units(anime: KindRecap, manga: KindRecap, animate: Boolean, active: Boolean) {
    Heading(t("Episódios e capítulos"), t("Inclui obras que ainda estão em andamento"))
    val missing = !anime.unitsConsumed.isAvailable || !manga.unitsConsumed.isAvailable
    MetroFill(reserve = if (missing) 120.dp else 0.dp) {
        MetroBand(1.3f) { MetroNumber(t("Episódios"), anime.unitsConsumed.value, Metro.violet, animate, Modifier.weight(1f).fillMaxHeight(), 0, 96) }
        MetroBand(1f) {
            MetroNumber(t("Capítulos"), manga.unitsConsumed.value, Metro.orange, animate, Modifier.weight(1.3f).fillMaxHeight(), 1, 64)
            val total = listOfNotNull(anime.unitsConsumed.value, manga.unitsConsumed.value).takeIf { it.isNotEmpty() }?.sum()
            MetroNumber(t("No total"), total, Metro.teal, animate, Modifier.weight(1f).fillMaxHeight(), 2, 44)
        }
    }
    if (missing) Unavailable(HISTORY_LIMITS())
}

@Composable
private fun TimeWatched(anime: KindRecap, animate: Boolean, active: Boolean) {
    val p = AppTheme.palette
    Heading(t("Tempo assistido"))
    val w = anime.minutes.value
    if (w == null) { Unavailable(HISTORY_LIMITS()); return }
    val hours = (w.minutes / 60).toInt()
    MetroFill(reserve = 110.dp) {
        MetroBand(1.3f) { MetroNumber(t("Horas"), hours, Metro.cobalt, animate, Modifier.weight(1f).fillMaxHeight(), 0, 96) }
        MetroBand(1f) {
            MetroNumber(t("Dias"), hours / 24, Metro.teal, animate, Modifier.weight(1f).fillMaxHeight(), 1, 56)
            MetroNumber(t("Episódios"), anime.unitsConsumed.value, Metro.violet, animate, Modifier.weight(1f).fillMaxHeight(), 2, 56)
        }
    }
    if (anime.minutes.certainty == Certainty.ESTIMATE) EstimateTag()
    Text(t("Episódios do ano × duração média do episódio informada pelo AniList."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
    if (w.withoutDuration > 0) Text(
        t("{0} animes sem duração conhecida ficaram fora da conta (subtotal parcial).", w.withoutDuration),
        style = MaterialTheme.typography.bodySmall, color = p.textTertiary,
    )
}

@Composable
private fun Best(nav: Nav, anime: List<RecapTitle>, manga: List<RecapTitle>, media: Map<Int, Media>) {
    val s = LocalSettings.current
    Heading(t("Melhores do ano"), t("Suas maiores notas entre as obras concluídas"))
    if (anime.isEmpty() && manga.isEmpty()) { Unavailable(t("Nenhuma obra concluída no ano tem nota.")); return }
    val groups = listOf(Triple(t("Animes"), anime, Metro.cobalt), Triple(t("Mangás"), manga, Metro.crimson)).filter { it.second.isNotEmpty() }
    MetroFill(minHeight = (groups.sumOf { it.second.size } * 84).dp) {
        var order = 0
        groups.forEach { (label, titles, color) ->
            Text(label, style = MaterialTheme.typography.titleMedium)
            titles.forEachIndexed { i, rt ->
                MetroBand(if (i == 0) 1.4f else 1f) {
                    CoverTile(nav, rt, media, "$label · #${i + 1}", color, order++, Modifier.weight(1f).fillMaxHeight()) {
                        Box(Modifier.padding(top = 4.dp)) { ScoreView(rt.scoreRaw, rt.special, s.primaryScore, null, ScoreSize.Normal) }
                    }
                }
            }
        }
    }
}

/** Obra como bloco largo: a capa ocupa o lado esquerdo inteiro e o resto é um bloco vivo com título e nota. */
@Composable
private fun CoverTile(nav: Nav, rt: RecapTitle, media: Map<Int, Media>, label: String, color: Color, order: Int, modifier: Modifier, trailing: @Composable () -> Unit = {}) {
    val s = LocalSettings.current
    val m = media[rt.mediaId]
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Metro.gap)) {
        Box(Modifier.fillMaxHeight().aspectRatio(0.7f).background(Color.Black.copy(alpha = 0.4f)).clickable { nav.detail(rt.mediaId) }) {
            coil3.compose.AsyncImage(
                m?.coverLarge ?: m?.coverMedium, null, contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(with(dev.viko.listaanimes.ui.components.LocalSettings.current) { if (m?.isAdult == true && blurAdult) Modifier.blur(24.dp) else Modifier }),
            )
        }
        MetroTile(label, color, Modifier.weight(1f).fillMaxHeight(), order, onClick = { nav.detail(rt.mediaId) }) {
            Text(m?.title(s.titleLanguage) ?: "#${rt.mediaId}", style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            trailing()
        }
    }
}

@Composable
private fun Genres(genres: List<Pair<String, Int>>, animate: Boolean, active: Boolean) {
    Heading(t("Gêneros favoritos"), t("Mais frequentes entre as obras concluídas"))
    if (genres.isEmpty()) { Unavailable(t("As obras concluídas no ano não têm gêneros informados.")); return }
    val accent = AppTheme.palette.accent
    // O primeiro gênero ganha o bloco largo; os seguintes vêm em pares e depois em trios, cada vez menores.
    val rest = genres.drop(1)
    val lines = buildList {
        rest.take(2).takeIf { it.isNotEmpty() }?.let { add(it) }
        rest.drop(2).chunked(3).forEach { add(it) }
    }
    MetroFill(minHeight = (130 + lines.size * 76).dp) {
        val (g0, n0) = genres.first()
        MetroBand(1.5f) {
            MetroTile(t("{0} obras", n0), accent, Modifier.weight(1f).fillMaxHeight(), 0) {
                Text(dev.viko.listaanimes.i18n.tc("genre", g0), style = Metro.number(44), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        var order = 1
        lines.forEachIndexed { row, line ->
            MetroBand(if (row == 0) 1.1f else 0.85f) {
                line.forEach { (g, n) ->
                    MetroTile(t("{0} obras", n), Metro.cycle[order % Metro.cycle.size], Modifier.weight(1f).fillMaxHeight(), order++) {
                        Text(dev.viko.listaanimes.i18n.tc("genre", g), style = if (row == 0) Metro.number(26) else MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Normal), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun Months(byMonth: Map<Int, Int>, busiest: List<Int>, animate: Boolean, active: Boolean) {
    val p = AppTheme.palette
    Heading(t("Mês mais ativo"), t("Obras concluídas por mês"))
    if (busiest.isEmpty()) { Unavailable(t("Nenhuma obra concluída com data completa no ano.")); return }
    val max = byMonth.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    // O mês mais ativo no bloco grande e os doze meses como um calendário de blocos; a luz de cada mês é mais
    // forte quanto mais obras você terminou nele.
    MetroFill(minHeight = 360.dp) {
        MetroBand(1.4f) {
            MetroTile(t("{0} obras", byMonth[busiest[0]] ?: 0), p.accent, Modifier.weight(1f).fillMaxHeight(), 0) {
                Text(
                    if (busiest.size == 1) monthName(busiest[0]) else t("Empate: {0}", busiest.joinToString(", ") { monthName(it, short = true) }),
                    style = Metro.number(if (busiest.size == 1) 52 else 28), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        (1..12).chunked(4).forEach { quarter ->
            MetroBand(1f) {
                quarter.forEach { m ->
                    val n = byMonth[m] ?: 0
                    val color = if (m in busiest) p.accent else androidx.compose.ui.graphics.lerp(Color(0xFF1A1A1A), Metro.steel, n / max.toFloat())
                    Box(Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = t("{0}: {1} obras", monthName(m), n) }) {
                        MetroTile(monthName(m, short = true).take(3), color, Modifier.fillMaxSize(), m) {
                            Text(if (n > 0) "$n" else "", style = Metro.number(30), color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Longest(nav: Nav, anime: KindRecap, manga: KindRecap, media: Map<Int, Media>) {
    Heading(t("Obras mais longas"), t("Entre as concluídas com tamanho conhecido"))
    if (!anime.longest.isAvailable && !manga.longest.isAvailable) { Unavailable(t("Nenhuma obra concluída no ano tem tamanho conhecido.")); return }
    MetroFill {
        anime.longest.value?.let { MetroBand(1f) { LongCard(nav, t("Anime"), it, media, t("{0} episódios", it.episodes ?: 0), Metro.violet, 0) } }
        manga.longest.value?.let { MetroBand(1f) { LongCard(nav, t("Mangá"), it, media, t("{0} capítulos", it.chapters ?: 0), Metro.orange, 1) } }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.LongCard(nav: Nav, label: String, rt: RecapTitle, media: Map<Int, Media>, size: String, color: Color, order: Int) {
    CoverTile(nav, rt, media, label, color, order, Modifier.weight(1f).fillMaxHeight()) {
        Text(size, style = Metro.number(30), color = Color.White, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ScoresPage(anime: KindRecap, manga: KindRecap, animate: Boolean, active: Boolean) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    Heading(t("Notas"), t("Só obras concluídas no ano com nota"))
    val raws = anime.scores + manga.scores
    if (raws.isEmpty()) { Unavailable(t("Nenhuma obra concluída no ano tem nota.")); return }
    val dist = remember(raws, s.primaryScore) { ScoreBuckets.distribution(raws, s.primaryScore) }
    MetroFill(minHeight = 140.dp, reserve = (dist.size * 30).dp) {
        MetroBand(1f) {
            listOf(Triple(t("Média anime"), anime, Metro.cobalt), Triple(t("Média mangá"), manga, Metro.crimson)).forEachIndexed { i, (label, k, color) ->
                MetroTile(label, color, Modifier.weight(1f).fillMaxHeight(), i) {
                    val avg = k.averageScore.value
                    if (avg == null) Text("–", style = Metro.number(40), color = Color.White.copy(alpha = 0.7f))
                    else androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides Color.White) {
                        ScoreView(avg.roundToInt(), null, s.primaryScore, s.secondaryScore, ScoreSize.Large)
                    }
                }
            }
        }
    }
    val max = dist.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    dist.forEach { (b, n) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(b.label, style = Mono.style(13), modifier = Modifier.width(56.dp), maxLines = 1)
            GrowBar(n / max.toFloat(), animate, active, highlight = n == max, modifier = Modifier.weight(1f).height(14.dp))
            Text("$n", style = Mono.style(12), color = p.textSecondary, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
        }
    }
}

@Composable
private fun Summary(nav: Nav, year: Int, data: RecapResult) {
    Heading(t("Seu {0}", year))
    SummaryWall(nav, data)
    Spacer(Modifier.height(12.dp))
    Text(t("Compartilhar"), style = MaterialTheme.typography.titleLarge.copy(fontFamily = Display))
    Text(t("Escolha o que entra na imagem."), style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary)
    RecapShare(year, data)
}

/** Mural do ano: os números grandes em blocos coloridos, as capas das melhores e o gênero e o mês do ano. */
@Composable
private fun SummaryWall(nav: Nav, data: RecapResult) {
    val r = data.recap
    data class Tile(val label: String, val value: String, val color: Color)
    val tiles = buildList {
        val done = r.anime.completed + r.manga.completed
        if (done > 0) add(Tile(t("Concluídas"), "$done", Metro.emerald))
        r.anime.unitsConsumed.value?.takeIf { it > 0 }?.let { add(Tile(t("Episódios"), "$it", Metro.violet)) }
        r.manga.unitsConsumed.value?.takeIf { it > 0 }?.let { add(Tile(t("Capítulos"), "$it", Metro.orange)) }
        r.anime.minutes.value?.takeIf { it.minutes >= 60 }?.let { add(Tile(t("Horas"), "${it.minutes / 60}", Metro.cobalt)) }
        r.genres.firstOrNull()?.let { add(Tile(t("Gênero do ano"), dev.viko.listaanimes.i18n.tc("genre", it.first), Metro.magenta)) }
        r.busiestMonths.value?.singleOrNull()?.let { add(Tile(t("Mês mais ativo"), monthName(it).replaceFirstChar { c -> c.titlecase(I18n.locale) }, Metro.teal)) }
    }
    // Mosaico em vez de grade fixa: o primeiro número ocupa a largura toda e fica grande; os outros números
    // vêm em pares de larguras alternadas; gênero e mês (texto) ficam lado a lado no fim. Um bloco que sobra
    // sozinho estica até a borda, sem deixar buraco.
    data class Cell(val tile: Tile, val weight: Float)
    data class Line(val cells: List<Cell>, val height: androidx.compose.ui.unit.Dp, val hero: Boolean = false)
    val numbers = tiles.filter { it.value.length <= 6 }
    val words = tiles.filter { it.value.length > 6 }
    val lines = buildList {
        numbers.firstOrNull()?.let { add(Line(listOf(Cell(it, 1f)), screenH(0.26f), hero = true)) }
        numbers.drop(1).chunked(2).forEachIndexed { i, pair ->
            val w = if (i % 2 == 0) listOf(1.35f, 1f) else listOf(1f, 1.35f)
            add(Line(pair.mapIndexed { j, tile -> Cell(tile, if (pair.size == 1) 1f else w[j]) }, screenH(0.17f)))
        }
        words.chunked(2).forEach { pair -> add(Line(pair.map { Cell(it, 1f) }, screenH(0.15f))) }
    }
    val accent = AppTheme.palette.accent
    var k = 0
    Column(verticalArrangement = Arrangement.spacedBy(Metro.gap)) {
        lines.forEach { line ->
            MetroRow(line.height) {
                line.cells.forEach { (tile, weight) ->
                    val numeric = tile.value.length <= 6
                    MetroTile(tile.label, if (line.hero) accent else tile.color, Modifier.weight(weight).fillMaxHeight(), k++) {
                        Text(
                            tile.value, color = Color.White, maxLines = if (numeric) 1 else 2, overflow = TextOverflow.Ellipsis,
                            style = when {
                                line.hero -> Metro.number(80)
                                numeric -> Metro.number(44)
                                else -> Metro.number(26)
                            },
                        )
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(Metro.gap))
    val best = (r.anime.topRated + r.manga.topRated).sortedByDescending { it.scoreRaw }.mapNotNull { data.media[it.mediaId] }.filter { !it.isAdult }.take(3)
    if (best.isNotEmpty()) {
        Text(t("Melhores do ano"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(Metro.gap), modifier = Modifier.fillMaxWidth()) {
            best.forEachIndexed { i, m ->
                Box(Modifier.weight(1f).aspectRatio(0.7f).clickable { nav.detail(m.id) }) {
                    coil3.compose.AsyncImage(m.coverLarge ?: m.coverMedium, m.titleRomaji, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Text(
                        "${i + 1}", style = Metro.number(24), color = Color.White,
                        modifier = Modifier.align(Alignment.BottomStart).background(accent).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

/** Texto curto sobre os limites do histórico (detalhes em docs/RETROSPECTIVA.md). */
@Suppress("FunctionName")
private fun HISTORY_LIMITS() = t("O histórico do AniList não cobre o ano inteiro para esta conta (atividades apagadas, histórico desligado ou busca interrompida). O app não inventa números que faltam.")
