package dev.viko.listaanimes.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.data.repo.KindStats
import dev.viko.listaanimes.data.repo.LocalStats
import dev.viko.listaanimes.domain.AdultMode
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.StatsGroup
import dev.viko.listaanimes.domain.score.ScoreBuckets
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.FaceIcon
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.StatusIcon
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.faceColor
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import dev.viko.listaanimes.ui.theme.statusColor
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** O que uma aba mostra. [fromList]: contado a partir da lista, então cada barra abre exatamente as obras que contou. */
data class StatsPart(val kind: MediaKind, val stats: KindStats, val scores: List<Int>, val fromList: Boolean, val adult: Boolean?)

class StatsViewModel(private val c: AppContainer, private val userId: Int) : ViewModel() {
    data class State(val name: String, val anime: StatsPart, val manga: StatsPart, val hentai: List<StatsPart>, val hentaiTab: AdultMode.StatsTab)

    val state = MutableStateFlow<State?>(null)
    val error = MutableStateFlow<String?>(null)

    init { load() }

    fun showOthersAdult() = viewModelScope.launch { c.settings.setOthersAdult(true); load() }

    fun load() = viewModelScope.launch {
        error.value = null
        try {
            val mine = c.settings.viewerIdNow() == userId
            val s = c.settings.current()
            // A minha lista já está no aparelho; a de outra pessoa vem do AniList (com o mesmo filtro de adulto da lista dela no app).
            suspend fun list(kind: MediaKind): List<Pair<ListEntry, Media>>? =
                (if (mine) c.lists.observe(kind).first() else runCatching { c.social.userList(userId, kind) }.getOrNull())
                    ?.mapNotNull { e -> e.media?.let { e.entry to it } }
                    ?.filter { mine || !it.second.isAdult || (s.showAdult && s.othersAdult) }
            val a = async { list(MediaKind.ANIME) }
            val m = async { list(MediaKind.MANGA) }
            val remote = c.social.stats(userId)
            val anime = a.await(); val manga = m.await()
            val adultTab = AdultMode.statsTab(s.showAdult, mine, s.othersAdult)
            val split = adultTab != AdultMode.StatsTab.HIDDEN
            fun part(kind: MediaKind, items: List<Pair<ListEntry, Media>>?, fallback: KindStats, adult: Boolean?): StatsPart {
                // Sem a lista (falha de rede no perfil de outra pessoa), valem os números do AniList, sem abrir as obras.
                if (items == null) return StatsPart(kind, fallback, emptyList(), false, adult)
                val shown = if (adult == null) items else items.filter { it.second.isAdult == adult }
                return StatsPart(kind, LocalStats.build(kind, shown), shown.map { it.first.scoreRaw }, true, adult)
            }
            state.value = State(
                remote.name,
                part(MediaKind.ANIME, anime, remote.anime, if (split) false else null),
                part(MediaKind.MANGA, manga, remote.manga, if (split) false else null),
                // Sem a lista não dá para saber quais são adultas: os totais do AniList misturam tudo.
                if (adultTab != AdultMode.StatsTab.SHOWN) emptyList() else listOfNotNull(
                    anime?.let { part(MediaKind.ANIME, it, remote.anime, true) }, manga?.let { part(MediaKind.MANGA, it, remote.manga, true) },
                ).filter { it.stats.count > 0 },
                adultTab,
            )
        } catch (e: Exception) {
            error.value = e.toUserMessage()
        }
    }
}

/** Aba Hentai de outra pessoa com "18+ nas listas de outras pessoas" desligado: liga dali mesmo. */
@Composable
private fun OthersAdultOff(onShow: () -> Unit) = Column(Modifier.padding(horizontal = 20.dp, vertical = 24.dp)) {
    Text(t("O 18+ nas listas de outras pessoas está desligado."), style = MaterialTheme.typography.bodyLarge)
    androidx.compose.material3.TextButton(onClick = onShow, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text(t("Ligar e mostrar")) }
}

/** Nome do grupo, no topo da lista aberta por uma barra. */
fun statsGroupLabel(g: StatsGroup, kind: MediaKind): String = when (g.type) {
    StatsGroup.Type.SCORE -> g.scoreParts()?.let { (system, order) -> ScoreBuckets.axis(system).firstOrNull { it.order == order }?.label }?.let { t("Nota {0}", it) } ?: t("Notas")
    StatsGroup.Type.ALL -> t("Todas")
    StatsGroup.Type.FORMAT -> Labels.format(g.value)
    StatsGroup.Type.STATUS -> ListStatus.entries.firstOrNull { it.name == g.value }?.label(kind) ?: g.value
    StatsGroup.Type.LENGTH -> if (kind == MediaKind.ANIME) t("{0} episódios", g.value) else t("{0} capítulos", g.value)
    StatsGroup.Type.GENRE, StatsGroup.Type.TAG -> g.value
}

@Composable
fun StatsScreen(nav: Nav, userId: Int) {
    val vm = appViewModel(key = "stats-$userId") { StatsViewModel(it, userId) }
    val state by vm.state.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    val mineId by dev.viko.listaanimes.ui.nav.LocalContainer.current.settings.viewerId.collectAsStateWithLifecycle(null)
    val st = state
    if (st != null && st.hentaiTab == AdultMode.StatsTab.HIDDEN && tab > 1) tab = 0

    Column(Modifier.fillMaxSize()) {
        TopBar(st?.name?.let { t("Estatísticas de {0}", it) } ?: t("Estatísticas"), onBack = nav::back)
        error?.let { MessageBar(it, t("Tentar de novo")) { vm.load() } }
        Segmented(listOfNotNull(t("Anime"), t("Mangá"), t("Hentai").takeIf { st != null && st.hentaiTab != AdultMode.StatsTab.HIDDEN }), tab, { tab = it }, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (st == null) {
            if (error == null) dev.viko.listaanimes.ui.components.SkeletonRows(6)
            return@Column
        }
        if (tab > 1 && st.hentaiTab == AdultMode.StatsTab.LOCKED) { OthersAdultOff { vm.showOthersAdult() }; return@Column }
        val parts = when (tab) { 0 -> listOf(st.anime); 1 -> listOf(st.manga); else -> st.hentai }
        if (parts.all { it.stats.count == 0 }) { EmptyState(t("Nada na lista ainda.")); return@Column }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            parts.forEach { part ->
                val open: ((StatsGroup) -> Unit)? = if (!part.fromList) null else { g ->
                    val group = g.copy(adult = part.adult)
                    if (mineId == userId) nav.list(part.kind, group) else nav.userList(userId, st.name, part.kind, null, group)
                }
                val all = { g: StatsGroup -> if (mineId == userId) nav.list(part.kind, g) else nav.userList(userId, st.name, part.kind, null, g) }
                PartView(part, open) {
                    // Só a parte desta aba; sem divisão, a lista inteira.
                    val name = if (mineId == userId) t("Ver a lista") else t("Ver a lista de {0}", st.name)
                    dev.viko.listaanimes.ui.components.LinkRow(name, sub = t("Toque numa tag, gênero ou barra abaixo para abrir já filtrada.").takeIf { open != null }) {
                        all(StatsGroup(StatsGroup.Type.ALL, "", part.adult))
                    }
                }
            }
            if (mineId == userId) RecapEntry(nav, Modifier.padding(horizontal = 20.dp, vertical = 16.dp))
        }
    }
}

@Composable
private fun PartView(part: StatsPart, open: ((StatsGroup) -> Unit)?, list: @Composable () -> Unit) {
    val k = part.stats
    val total = k.count
    Overview(part, open)
    list()
    HBars(t("Tags mais vistas"), k.tags, total, open?.let { o -> { i -> o(StatsGroup(StatsGroup.Type.TAG, k.tags[i].first)) } })
    ScoreChart(part.scores, open)
    LengthChart(part.kind, k, open)
    StatusBars(part.kind, k, open)
    HBars(t("Formatos"), k.formats.map { Labels.format(it.first) to it.second }, total, open?.let { o -> { i -> o(StatsGroup(StatsGroup.Type.FORMAT, k.formats[i].first)) } })
    HBars(t("Gêneros mais vistos"), k.genres.map { it.first to it.second }, total, open?.let { o -> { i -> o(StatsGroup(StatsGroup.Type.GENRE, k.genres[i].first)) } })
}

// ---------------- Resumo ----------------

/** O total em destaque e o resto em linhas de texto, sem blocos. */
@Composable
private fun Overview(part: StatsPart, open: ((StatsGroup) -> Unit)?) {
    val locale = dev.viko.listaanimes.i18n.I18n.locale
    val s = LocalSettings.current
    val p = AppTheme.palette
    val k = part.stats
    val md = ScoreBuckets.meanAndDeviation(part.scores)
    fun n(v: Int) = "%,d".format(locale, v)
    fun days(minutes: Int) = "%.1f".format(locale, minutes / 1440.0)
    val anime = part.kind == MediaKind.ANIME
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        // O total abre a lista desta aba; na de conteúdo adulto, só essas obras.
        Row(
            if (open != null) Modifier.pressable(onClick = { open(StatsGroup(StatsGroup.Type.ALL, "")) }) else Modifier,
            verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(n(k.count), style = Mono.style(40, androidx.compose.ui.text.font.FontWeight.SemiBold), color = p.text)
            Text(if (anime) t("animes") else t("mangás"), style = MaterialTheme.typography.titleMedium, color = p.textSecondary, modifier = Modifier.padding(bottom = 8.dp))
        }
        if (anime) {
            Line(t("Episódios assistidos"), n(k.secondary))
            Line(t("Dias assistidos"), days(k.progress))
            Line(t("Dias planejados"), days(k.planned))
        } else {
            Line(t("Capítulos lidos"), n(k.progress))
            Line(t("Volumes lidos"), n(k.secondary))
            Line(t("Capítulos planejados"), n(k.planned))
        }
        if (md != null) {
            Line(t("Nota média")) { ScoreView(md.first.toInt(), null, s.primaryScore, s.secondaryScore, ScoreSize.Normal) }
            Line(t("Desvio padrão"), "%.1f".format(locale, md.second))
        }
    }
}

@Composable
private fun Line(label: String, value: String) = Line(label) { Text(value, style = Mono.style(15), color = AppTheme.palette.text) }

@Composable
private fun Line(label: String, value: @Composable () -> Unit) {
    val p = AppTheme.palette
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, modifier = Modifier.weight(1f))
        value()
    }
}

// ---------------- Gráficos ----------------

/** Título de cada gráfico, separado do anterior só por uma linha. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp))
        content()
    }
}

private fun percent(n: Int, total: Int): String = if (total <= 0) "0%" else "${(n * 100.0 / total).let { if (it in 0.01..0.99) "<1" else "%.0f".format(it) }}%"

/** Colunas numa cor só, com o valor em cima. Tocar numa coluna abre as obras dela; coluna vazia não abre nada. */
@Composable
private fun <T> Columns(items: List<Pair<T, Int>>, name: (T) -> String, onOpen: ((T) -> Unit)?, axis: @Composable (T) -> Unit) {
    val p = AppTheme.palette
    val total = items.sumOf { it.second }
    val max = (items.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEach { (label, n) ->
            val frac by animateFloatAsState(n / max.toFloat(), label = "bar")
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(4.dp))
                    .then(if (onOpen != null && n > 0) Modifier.pressable(onClick = { onOpen(label) }) else Modifier)
                    .semantics(mergeDescendants = true) { contentDescription = t("{0}: {1} títulos ({2})", name(label), n, percent(n, total)) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(Modifier.fillMaxWidth().height(140.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text("$n", style = Mono.style(11), color = if (n > 0) p.text else p.textTertiary, maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.fillMaxWidth(0.7f).fillMaxHeight(if (n > 0) (frac.coerceIn(0f, 1f) * 0.85f).coerceAtLeast(0.02f) else 0f)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)).background(p.accent),
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
                Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) { axis(label) }
            }
        }
    }
}

@Composable
private fun ScoreChart(raws: List<Int>, open: ((StatsGroup) -> Unit)?) {
    val system = LocalSettings.current.primaryScore
    val dist = remember(raws, system) { ScoreBuckets.distribution(raws, system) }
    if (dist.sumOf { it.second } == 0) return
    Section(t("Notas")) {
        Columns(dist, { it.label }, open?.let { o -> { b -> o(StatsGroup.score(system, b.order)) } }) { b ->
            if (b.faceLevel != null) FaceIcon(b.faceLevel, faceColor(b.faceLevel, threeFaces = dist.size == 3), 20.dp, label = b.label)
            else Text(b.label, style = Mono.style(11), color = AppTheme.palette.textSecondary, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun LengthChart(kind: MediaKind, k: KindStats, open: ((StatsGroup) -> Unit)?) {
    if (k.lengths.isEmpty()) return
    Section(if (kind == MediaKind.ANIME) t("Quantidade de episódios") else t("Quantidade de capítulos")) {
        Columns(k.lengths, { it }, open?.let { o -> { l -> o(StatsGroup(StatsGroup.Type.LENGTH, l)) } }) { l ->
            Text(l, style = Mono.style(10), color = AppTheme.palette.textSecondary, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

/** Status com a cor e o ícone de cada um (os mesmos do resto do app). */
@Composable
private fun StatusBars(kind: MediaKind, k: KindStats, open: ((StatsGroup) -> Unit)?) {
    val order = LocalSettings.current.statusOrder
    val rows = k.statuses.sortedBy { order.indexOf(it.first) }
    if (rows.isEmpty()) return
    val max = rows.maxOf { it.second }.coerceAtLeast(1)
    val total = rows.sumOf { it.second }
    Section(t("Status")) {
        rows.forEach { (st, n) ->
            val col = statusColor(st)
            BarRow(st.label(kind), n, total, n / max.toFloat(), col, open?.let { o -> { o(StatsGroup(StatsGroup.Type.STATUS, st.name)) } }) {
                StatusIcon(st, kind, col, 18.dp)
                Spacer(Modifier.width(8.dp))
            }
        }
    }
}

/** Barras em ordem (formatos, gêneros, tags): as [FIRST] maiores e o resto a um toque. */
@Composable
private fun HBars(title: String, rows: List<Pair<String, Int>>, total: Int, onOpen: ((Int) -> Unit)?) {
    if (rows.isEmpty()) return
    val p = AppTheme.palette
    var all by rememberSaveable(title) { mutableStateOf(false) }
    val max = rows.maxOf { it.second }.coerceAtLeast(1)
    Section(title) {
        rows.take(if (all) rows.size else FIRST).forEachIndexed { i, (label, n) -> BarRow(label, n, total, n / max.toFloat(), p.accent, onOpen?.let { o -> { o(i) } }) }
        if (rows.size > FIRST) Text(
            if (all) t("Mostrar menos") else t("Ver mais {0}", rows.size - FIRST), style = MaterialTheme.typography.labelLarge, color = p.accent,
            modifier = Modifier.pressable(onClick = { all = !all }).padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

private const val FIRST = 8

@Composable
private fun BarRow(label: String, n: Int, total: Int, frac: Float, color: androidx.compose.ui.graphics.Color, onOpen: (() -> Unit)?, leading: (@Composable () -> Unit)? = null) {
    val p = AppTheme.palette
    val f by animateFloatAsState(frac.coerceIn(0f, 1f), label = "hbar")
    Column(Modifier.fillMaxWidth().then(if (onOpen != null) Modifier.pressable(onClick = onOpen, scaleTo = 0.99f) else Modifier).padding(horizontal = 20.dp, vertical = 9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("$n", style = Mono.style(13), color = p.text)
            Text(percent(n, total), style = Mono.style(12), color = p.textTertiary, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
        }
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(3.dp).background(p.divider)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceAtLeast(0.01f)).background(color))
        }
    }
}
