package dev.viko.listaanimes.ui.screens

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
                    if (!refresh && cached.historyComplete) { state.value = RecapState.Ready(cached); return@launch }
                    state.value = RecapState.Loading(0)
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
    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding()) {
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
            } else RecapPager(nav, vm, st)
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
private fun androidx.compose.foundation.layout.ColumnScope.RecapPager(nav: Nav, vm: RecapViewModel, st: RecapState.Ready) {
    val p = AppTheme.palette
    val data = st.data
    val recap = data.recap
    val pages = if (recap.isEmpty) listOf(RecapPage.OPENING) else RecapPage.entries
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val still = remember { reducedMotion(ctx) }
    fun go(i: Int) = scope.launch { if (still) pager.scrollToPage(i) else pager.animateScrollToPage(i) }
    BackHandler(enabled = pager.currentPage > 0) { go(pager.currentPage - 1) }

    val open = RecapPeriod.isOpen(vm.year, LocalDate.now())
    RecapTopBar(nav, vm.year) {
        if (pages.size > 1 && pager.currentPage < pages.lastIndex) TextButton(onClick = { go(pages.lastIndex) }) { Text(t("Pular para o resumo")) }
    }
    if (pages.size > 1) ProgressSegments(pages.size, pager.currentPage, pager.currentPageOffsetFraction)
    if (st.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), color = p.accent)
    st.refreshError?.let { dev.viko.listaanimes.ui.components.MessageBar(it, t("Tentar de novo")) { vm.load(refresh = true) } }

    HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth(), key = { pages[it].name }) { i ->
        val page = pages[i]
        // Anima só na primeira vez que a página aparece, e só se o sistema não pediu menos movimento.
        val animate = !still && i !in vm.played
        LaunchedEffect(pager.settledPage == i) { if (pager.settledPage == i) vm.played += i }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val active = pager.settledPage == i
            when (page) {
                RecapPage.OPENING -> Opening(data, open, onRefresh = { vm.load(refresh = true) }, refreshing = st.refreshing)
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
@Composable
private fun CountUp(target: Int, animate: Boolean, style: androidx.compose.ui.text.TextStyle = Mono.style(48, FontWeight.SemiBold)) {
    val v = remember(target) { Animatable(if (animate) 0f else target.toFloat()) }
    LaunchedEffect(target, animate) {
        if (animate) v.animateTo(target.toFloat(), tween(900, easing = FastOutSlowInEasing)) else v.snapTo(target.toFloat())
    }
    Text(number(v.value.roundToInt()), style = style, color = AppTheme.palette.text)
}

/** Barra que cresce até [fraction] ao entrar na página. */
@Composable
private fun GrowBar(fraction: Float, animate: Boolean, active: Boolean, highlight: Boolean = true, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    val target = if (active || !animate) fraction else 0f
    val f by animateFloatAsState(target, if (animate) tween(700, easing = FastOutSlowInEasing) else tween(0), label = "barra")
    Box(modifier.clip(RoundedCornerShape(4.dp)).background(p.surfaceAlt)) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f)).background(if (highlight) p.accent else p.textTertiary))
    }
}

private fun number(n: Int) = java.text.NumberFormat.getIntegerInstance(I18n.locale).format(n)

@Composable
private fun Heading(title: String, subtitle: String? = null) {
    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
    subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = AppTheme.palette.textSecondary) }
}

@Composable
private fun Unavailable(reason: String) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.surfaceAlt).padding(16.dp)) {
        Text(t("Indisponível"), style = MaterialTheme.typography.titleMedium)
        Text(reason, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
    }
}

@Composable
private fun EstimateTag() {
    val p = AppTheme.palette
    Text(
        t("estimativa"), style = MaterialTheme.typography.labelMedium, color = p.accent,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(p.accent.copy(alpha = 0.15f)).padding(horizontal = 8.dp, vertical = 2.dp),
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
private fun Opening(data: RecapResult, open: Boolean, onRefresh: () -> Unit, refreshing: Boolean) {
    val p = AppTheme.palette
    val r = data.recap
    Spacer(Modifier.height(24.dp))
    Text(t("Seu {0} no Listonatha", r.year), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold))
    Text(
        if (open) t("Dados até {0}", recapDate(data.dataUntil)) else t("1º de janeiro a 31 de dezembro de {0}", r.year),
        style = MaterialTheme.typography.bodyLarge, color = p.textSecondary,
    )
    if (open) TextButton(onClick = onRefresh, enabled = !refreshing) {
        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(t("Atualizar"))
    }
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
    Heading(t("Obras concluídas"), t("Com data de término no ano"))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KindNumber(t("Animes"), anime.completed, animate, Modifier.weight(1f))
        KindNumber(t("Mangás"), manga.completed, animate, Modifier.weight(1f))
    }
}

@Composable
private fun Units(anime: KindRecap, manga: KindRecap, animate: Boolean, active: Boolean) {
    Heading(t("Episódios e capítulos"), t("Inclui obras que ainda estão em andamento"))
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        KindNumber(t("Episódios"), anime.unitsConsumed.value, animate, Modifier.weight(1f))
        KindNumber(t("Capítulos"), manga.unitsConsumed.value, animate, Modifier.weight(1f))
    }
    if (!anime.unitsConsumed.isAvailable || !manga.unitsConsumed.isAvailable) Unavailable(HISTORY_LIMITS())
}

@Composable
private fun TimeWatched(anime: KindRecap, animate: Boolean, active: Boolean) {
    val p = AppTheme.palette
    Heading(t("Tempo assistido"))
    val w = anime.minutes.value
    if (w == null) { Unavailable(HISTORY_LIMITS()); return }
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CountUp((w.minutes / 60).toInt(), animate, Mono.style(56, FontWeight.SemiBold))
        Text(t("horas"), style = MaterialTheme.typography.titleLarge, color = p.textSecondary, modifier = Modifier.padding(bottom = 10.dp))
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
    Heading(t("Melhores do ano"), t("Suas maiores notas entre as obras concluídas"))
    if (anime.isEmpty() && manga.isEmpty()) { Unavailable(t("Nenhuma obra concluída no ano tem nota.")); return }
    if (anime.isNotEmpty()) TitleColumn(nav, t("Animes"), anime, media)
    if (manga.isNotEmpty()) TitleColumn(nav, t("Mangás"), manga, media)
}

@Composable
private fun TitleColumn(nav: Nav, label: String, titles: List<RecapTitle>, media: Map<Int, Media>) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    Text(label, style = MaterialTheme.typography.titleMedium)
    titles.forEachIndexed { i, rt ->
        val m = media[rt.mediaId]
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).pressable(onClick = { nav.detail(rt.mediaId) }).padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i + 1}", style = Mono.style(16, FontWeight.SemiBold), color = p.textTertiary, modifier = Modifier.width(24.dp))
            Cover(m?.coverMedium ?: m?.coverLarge, 44.dp, adult = m?.isAdult == true)
            Spacer(Modifier.width(12.dp))
            Text(m?.title(s.titleLanguage) ?: "#${rt.mediaId}", style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            ScoreView(rt.scoreRaw, rt.special, s.primaryScore, null, ScoreSize.Normal)
        }
    }
}

@Composable
private fun Genres(genres: List<Pair<String, Int>>, animate: Boolean, active: Boolean) {
    Heading(t("Gêneros favoritos"), t("Mais frequentes entre as obras concluídas"))
    if (genres.isEmpty()) { Unavailable(t("As obras concluídas no ano não têm gêneros informados.")); return }
    val max = genres.maxOf { it.second }.coerceAtLeast(1)
    genres.forEachIndexed { i, (g, n) ->
        Column {
            Row {
                Text(g, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Text(t("{0} obras", n), style = Mono.style(13), color = AppTheme.palette.textSecondary)
            }
            GrowBar(n / max.toFloat(), animate, active, highlight = i == 0, modifier = Modifier.fillMaxWidth().height(10.dp).padding(top = 2.dp))
        }
    }
}

@Composable
private fun Months(byMonth: Map<Int, Int>, busiest: List<Int>, animate: Boolean, active: Boolean) {
    val p = AppTheme.palette
    Heading(t("Mês mais ativo"), t("Obras concluídas por mês"))
    if (busiest.isEmpty()) { Unavailable(t("Nenhuma obra concluída com data completa no ano.")); return }
    Text(
        if (busiest.size == 1) monthName(busiest[0]) else t("Empate: {0}", busiest.joinToString(", ") { monthName(it) }),
        style = MaterialTheme.typography.titleLarge, color = p.accent,
    )
    val max = byMonth.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    BoxWithConstraints(Modifier.fillMaxWidth().height(180.dp)) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
            (1..12).forEach { m ->
                val n = byMonth[m] ?: 0
                Column(
                    Modifier.weight(1f).fillMaxHeight().semantics { contentDescription = t("{0}: {1} obras", monthName(m), n) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom,
                ) {
                    if (n > 0) Text("$n", style = Mono.style(11), color = p.textSecondary)
                    val target = if (active || !animate) n / max.toFloat() else 0f
                    val f by animateFloatAsState(target, if (animate) tween(700, delayMillis = m * 30) else tween(0), label = "mes")
                    Box(
                        Modifier.fillMaxWidth().fillMaxHeight(0.8f * f.coerceAtLeast(if (n > 0) 0.02f else 0f)).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(if (m in busiest) p.accent else p.textTertiary),
                    )
                    Text(monthName(m, short = true).take(3), style = MaterialTheme.typography.labelSmall, color = p.textTertiary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Longest(nav: Nav, anime: KindRecap, manga: KindRecap, media: Map<Int, Media>) {
    Heading(t("Obras mais longas"), t("Entre as concluídas com tamanho conhecido"))
    if (!anime.longest.isAvailable && !manga.longest.isAvailable) { Unavailable(t("Nenhuma obra concluída no ano tem tamanho conhecido.")); return }
    anime.longest.value?.let { LongCard(nav, t("Anime"), it, media, t("{0} episódios", it.episodes ?: 0)) }
    manga.longest.value?.let { LongCard(nav, t("Mangá"), it, media, t("{0} capítulos", it.chapters ?: 0)) }
}

@Composable
private fun LongCard(nav: Nav, label: String, rt: RecapTitle, media: Map<Int, Media>, size: String) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    val m = media[rt.mediaId]
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).pressable(onClick = { nav.detail(rt.mediaId) }).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(m?.coverLarge ?: m?.coverMedium, 72.dp, adult = m?.isAdult == true)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            Text(m?.title(s.titleLanguage) ?: "#${rt.mediaId}", style = MaterialTheme.typography.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(size, style = Mono.style(14), color = p.accent)
        }
    }
}

@Composable
private fun ScoresPage(anime: KindRecap, manga: KindRecap, animate: Boolean, active: Boolean) {
    val s = LocalSettings.current
    val p = AppTheme.palette
    Heading(t("Notas"), t("Só obras concluídas no ano com nota"))
    val raws = anime.scores + manga.scores
    if (raws.isEmpty()) { Unavailable(t("Nenhuma obra concluída no ano tem nota.")); return }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(t("Média anime") to anime, t("Média mangá") to manga).forEach { (label, k) ->
            Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(p.surfaceAlt).padding(16.dp)) {
                val avg = k.averageScore.value
                if (avg == null) Text("–", style = Mono.style(22), color = p.textTertiary)
                else ScoreView(avg.roundToInt(), null, s.primaryScore, s.secondaryScore, ScoreSize.Normal)
                Text(label, style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            }
        }
    }
    val dist = remember(raws, s.primaryScore) { ScoreBuckets.distribution(raws, s.primaryScore) }
    val max = dist.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    dist.forEach { (b, n) ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(b.label, style = Mono.style(13), modifier = Modifier.width(56.dp), maxLines = 1)
            GrowBar(n / max.toFloat(), animate, active, highlight = n == max, modifier = Modifier.weight(1f).height(10.dp))
            Text("$n", style = Mono.style(12), color = p.textSecondary, textAlign = TextAlign.End, modifier = Modifier.width(36.dp))
        }
    }
}

@Composable
private fun Summary(nav: Nav, year: Int, data: RecapResult) {
    Heading(t("Resumo"), t("Escolha o que entra na imagem para compartilhar"))
    RecapShare(year, data)
}

/** Texto curto sobre os limites do histórico (detalhes em docs/RETROSPECTIVA.md). */
@Suppress("FunctionName")
private fun HISTORY_LIMITS() = t("O histórico do AniList não cobre o ano inteiro para esta conta (atividades apagadas, histórico desligado ou busca interrompida). O app não inventa números que faltam.")
