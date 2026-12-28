package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.data.repo.BrowseParams
import dev.viko.listaanimes.domain.CurationRules
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.TitleGroup
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.FullScreenPanel
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

fun groupLabel(g: TitleGroup): String = when (g) { TitleGroup.ANIME -> t("Anime"); TitleGroup.MANGA -> t("Mangá"); TitleGroup.HENTAI -> t("Hentai") }

/** Adicionar obras sem sair da lista curada: a lista da pessoa e, ao digitar, a busca do AniList. Tocar põe ou tira. */
@Composable
fun CuratedAddPanel(chosen: Set<Int>, onToggle: (Media) -> Unit, onDismiss: () -> Unit) {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val p = AppTheme.palette
    var tab by remember { mutableStateOf(0) }
    var query by remember { mutableStateOf("") }
    var found by remember { mutableStateOf(emptyList<Media>()) }
    var searching by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val groups = remember(s.showAdult) { TitleGroup.entries.filter { it != TitleGroup.HENTAI || s.showAdult } }
    val group = groups.getOrElse(tab) { TitleGroup.ANIME }
    val rows by remember(c) { c.lists.observeAll() }.collectAsStateWithLifecycle(emptyList())
    val mine = remember(rows, group) { rows.sortedByDescending { it.entry.updatedAt }.mapNotNull { it.media }.filter { CurationRules.groupOf(it.kind, it.isAdult) == group } }
    LaunchedEffect(query, group) {
        found = emptyList(); failed = false; searching = false
        val q = query.trim()
        if (q.length < 2) return@LaunchedEffect
        searching = true
        delay(350)
        try {
            // Conteúdo adulto junta anime e mangá, como na aba do Início.
            val kinds = when (group) { TitleGroup.ANIME -> listOf(MediaKind.ANIME); TitleGroup.MANGA -> listOf(MediaKind.MANGA); TitleGroup.HENTAI -> MediaKind.entries }
            found = kinds.flatMap { k -> c.media.browse(BrowseParams(k, sort = listOf("SEARCH_MATCH"), search = q, adultOnly = group == TitleGroup.HENTAI && s.hentaiTab), 1).items }
                .filter { CurationRules.groupOf(it.kind, it.isAdult) == group }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
        searching = false
    }
    val shown = remember(query, mine, found) { CurationRules.candidates(query, mine, found) }

    FullScreenPanel(t("Adicionar obras"), onBack = onDismiss) {
        OutlinedTextField(
            query, { query = it }, singleLine = true, placeholder = { Text(t("Buscar pelo título")) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Segmented(groups.map { groupLabel(it) }, tab.coerceAtMost(groups.lastIndex), { tab = it }, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        if (searching) LinearProgressIndicator(Modifier.fillMaxWidth(), color = p.accent, trackColor = p.surfaceAlt)
        if (failed) MessageBar(t("Sem conexão com o AniList. Mostrando só a sua lista."))
        if (shown.isEmpty() && !searching) EmptyState(if (query.isBlank()) t("Digite um título para buscar.") else t("Nada encontrado."))
        LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = PaddingValues(bottom = 32.dp)) {
            items(shown, key = { it.id }) { m -> AddRow(m, m.id in chosen) { onToggle(m) } }
        }
    }
}

@Composable
private fun AddRow(m: Media, on: Boolean, onToggle: () -> Unit) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox, onValueChange = { onToggle() }).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(m.coverMedium ?: m.coverLarge, 40.dp, placeholder = m.coverColor, adult = m.isAdult)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(m.title(s.titleLanguage), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(Labels.format(m.format), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        Icon(
            if (on) Icons.Filled.CheckCircle else Icons.Outlined.AddCircleOutline, if (on) t("Tirar da lista") else t("Adicionar"),
            tint = if (on) p.accent else p.textSecondary, modifier = Modifier.size(26.dp),
        )
    }
}
