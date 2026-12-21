package dev.viko.listaanimes.ui.screens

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dev.viko.listaanimes.AppContainer
import dev.viko.listaanimes.domain.Compare
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MediaListRow
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.ScoreGlyph
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.SkeletonRows
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.coverKey
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CompareViewModel(private val c: AppContainer, private val userId: Int) : ViewModel() {
    val kind = MutableStateFlow(MediaKind.ANIME)
    val result = MutableStateFlow<Compare.Result?>(null)
    val error = MutableStateFlow<String?>(null)
    private val cache = mutableMapOf<MediaKind, Compare.Result>()

    fun load(k: MediaKind) {
        kind.value = k
        cache[k]?.let { result.value = it; error.value = null; return }
        result.value = null
        viewModelScope.launch {
            try {
                val mine = c.lists.observe(k).first()
                val theirs = c.social.userList(userId, k)
                val r = Compare.of(mine, theirs)
                cache[k] = r
                if (kind.value == k) { result.value = r; error.value = null }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = e.toUserMessage()
            }
        }
    }
}

/** Sua lista ao lado da de outra pessoa. Notas mostradas no seu sistema de nota. */
@Composable
fun CompareScreen(nav: Nav, userId: Int, name: String) {
    val vm = appViewModel(key = "compare-$userId") { CompareViewModel(it, userId) }
    val kind by vm.kind.collectAsStateWithLifecycle()
    val result by vm.result.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val s = LocalSettings.current
    val p = AppTheme.palette
    LaunchedEffect(Unit) { vm.load(kind) }
    Column(Modifier.fillMaxSize()) {
        TopBar(t("Você e {0}", name), onBack = nav::back)
        Segmented(listOf(t("Anime"), t("Mangá")), kind.ordinal, { vm.load(MediaKind.entries[it]) }, Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        error?.let { MessageBar(it) }
        val r = result
        if (r == null) { if (error == null) SkeletonRows(); return@Column }
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Text(t("{0} em comum", r.common), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
                Text(
                    r.affinity?.let { t("Compatibilidade de {0}% em {1} obras com nota dos dois", it, r.scoredTogether) } ?: t("Poucas obras com nota dos dois para calcular."),
                    style = MaterialTheme.typography.bodySmall, color = if (r.affinity != null) p.accent else p.textSecondary,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp),
                )
                ThinDivider()
            }
            item { SectionHeader(t("Onde vocês mais discordam"), r.disagreements.size) }
            if (r.disagreements.isEmpty()) item { EmptyState(t("Nenhuma obra com nota dos dois.")) }
            items(r.disagreements, key = { "d-${it.media.id}" }) { d ->
                Row(
                    Modifier.fillMaxWidth().clickable { nav.detail(d.media.id) }.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(d.media.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t("você") + "  ", style = MaterialTheme.typography.labelSmall, color = p.textTertiary)
                            ScoreGlyph(d.mine, s.primaryScore, null, 13, 14.dp, p.accent)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(name + "  ", style = MaterialTheme.typography.labelSmall, color = p.textTertiary, maxLines = 1)
                            ScoreGlyph(d.theirs, s.primaryScore, null, 13, 14.dp, p.textSecondary)
                        }
                    }
                }
            }
            item { SectionHeader(t("{0} amou e você não tem", name), r.theirPicks.size) }
            if (r.theirPicks.isEmpty()) item { EmptyState(t("Nada por aqui.")) }
            items(r.theirPicks, key = { "p-${it.entry.mediaId}" }) { row ->
                val k = coverKey("cmp", row.entry.mediaId)
                MediaListRow(row.media!!, k) { nav.detail(row.entry.mediaId, k) }
            }
        }
    }
}
