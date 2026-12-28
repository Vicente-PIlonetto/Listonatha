package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.ui.screens.toUserMessage
import dev.viko.listaanimes.data.repo.ActivityHistoryRepository
import dev.viko.listaanimes.domain.ActivityHistory
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.ProgressTimeline
import dev.viko.listaanimes.domain.TimelineDay
import dev.viko.listaanimes.domain.TimelineTitle
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.SkeletonRows
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** "Ep. 5–7, 9" ou "Cap. 12". */
fun timelineLabel(x: TimelineTitle): String {
    val ranges = x.ranges.joinToString(", ") { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" }
    val label = if (x.kind == MediaKind.ANIME) t("Ep. {0}", ranges) else t("Cap. {0}", ranges)
    return if (x.repeat) "$label · " + t("de novo") else label
}

/** Diário de episódios e capítulos (#52): mostra o que já está no aparelho e busca o resto um ano por vez, ao chegar no fim. */
class EpisodeHistoryViewModel(private val c: AppContainer) : ViewModel() {
    data class State(val days: List<TimelineDay>, val data: ActivityHistoryRepository.Timeline, val oldestAt: Long?, val done: Boolean)

    val state = MutableStateFlow<State?>(null)
    val loading = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)
    private val zone = ZoneId.systemDefault()
    private var job: Job? = null

    /** Um pedido que não trouxe nada mais antigo encerra a busca, para não ficar pedindo sem parar. */
    private var stuck = false
    private var searched = false

    init { viewModelScope.launch { rebuild(); load(LocalDate.now(zone).year) } }

    private suspend fun rebuild() {
        val data = c.activityHistory.timeline()
        val sync = c.activityHistory.syncState()
        state.value = State(ProgressTimeline.byDay(data.items, zone), data, sync?.oldestAt, sync?.reachedEnd == true || stuck)
    }

    private fun load(year: Int) {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            loading.value = true
            error.value = null
            var pages = 0
            val before = state.value?.oldestAt
            try {
                c.activityHistory.refresh(year, zone) { if (++pages % 4 == 0) viewModelScope.launch { rebuild() } }
                stuck = searched && c.activityHistory.syncState()?.oldestAt == before
                searched = true
                rebuild()
            } catch (e: CancellationException) { throw e } catch (e: Exception) {
                rebuild()
                error.value = e.toUserMessage()
            } finally { loading.value = false }
        }
    }

    /** O ano da atividade mais antiga que já veio (o começo dele ainda falta). */
    fun older() {
        val st = state.value ?: return
        if (!st.done) load(st.oldestAt?.let { ActivityHistory.yearOf(it, zone) } ?: LocalDate.now(zone).year)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeHistory(nav: Nav) {
    val vm = appViewModel { EpisodeHistoryViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    val p = AppTheme.palette
    val locale = I18n.locale
    val date = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val time = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    val st = state
    if (st == null || (st.days.isEmpty() && loading)) { SkeletonRows(8); return }
    LazyColumn(Modifier.fillMaxSize()) {
        st.days.forEach { d ->
            stickyHeader(key = "d-${d.date}") {
                Row(Modifier.fillMaxWidth().background(p.background).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.date.format(date).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text(
                        listOfNotNull(d.episodes.takeIf { it > 0 }?.let { t("{0} ep.", it) }, d.chapters.takeIf { it > 0 }?.let { t("{0} cap.", it) }).joinToString(" · "),
                        style = Mono.style(12), color = p.textSecondary,
                    )
                }
            }
            items(d.titles, key = { "${d.date}-${it.mediaId}" }) { x ->
                val m = st.data.media[x.mediaId]
                val old = st.data.snapshots[x.mediaId]
                Row(Modifier.fillMaxWidth().clickable { nav.detail(x.mediaId) }.padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Cover(m?.coverMedium ?: m?.coverLarge ?: old?.cover, 34.dp, placeholder = m?.coverColor, adult = m?.isAdult == true)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            m?.title(s.titleLanguage) ?: old?.titleRomaji ?: old?.titleEnglish ?: "#${x.mediaId}",
                            style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(timelineLabel(x), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    Text(Instant.ofEpochSecond(x.lastAt).atZone(ZoneId.systemDefault()).format(time), style = Mono.style(12), color = p.textTertiary)
                }
            }
        }
        item(key = "end") {
            when {
                error != null -> MessageBar(error!!, t("Tentar de novo")) { vm.older() }
                !st.done -> {
                    LaunchedEffect(st.oldestAt, loading) { if (!loading) vm.older() }
                    Text(t("Buscando registros mais antigos no AniList…"), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(20.dp))
                }
                st.days.isEmpty() -> EmptyState(t("Nenhum episódio marcado ainda."))
                else -> Text(t("Este é o começo do seu histórico."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary, modifier = Modifier.padding(20.dp))
            }
        }
    }
}
