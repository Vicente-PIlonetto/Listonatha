package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.panel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.domain.CuratedItem
import dev.viko.listaanimes.domain.CuratedList
import dev.viko.listaanimes.domain.CurationRules
import dev.viko.listaanimes.domain.Labels
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.CoverChoice
import dev.viko.listaanimes.ui.components.CoverMosaic
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.EmptyState
import dev.viko.listaanimes.ui.components.FullScreenPanel
import dev.viko.listaanimes.ui.components.LayoutToggle
import dev.viko.listaanimes.ui.components.ListCoverImage
import dev.viko.listaanimes.ui.components.ListCoverPicker
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.components.dragToReorder
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.components.rememberDragListState
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.launch

/** Página de uma lista de curadoria (#111). */
@Composable
fun CuratedListScreen(nav: Nav, id: String) {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val s = LocalSettings.current
    val scope = rememberCoroutineScope()
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)
    val completed by c.curation.completedIds.collectAsStateWithLifecycle(emptySet())
    val scores by c.curation.scores.collectAsStateWithLifecycle(emptyMap())
    val cur = curation ?: return
    val list = cur.list(id)
    if (list == null) {
        // Apagada (ou de outra conta depois da troca): volta sozinha.
        Column(Modifier.fillMaxSize().background(p.background)) {
            TopBar(t("Lista"), onBack = nav::back)
            EmptyState(t("Esta lista não existe mais."))
        }
        return
    }
    var editing by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    var coverPicker by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var noteFor by remember { mutableStateOf<CuratedItem?>(null) }
    fun change(f: (CuratedList) -> CuratedList) = scope.launch { c.curation.edit(id, f) }

    Column(Modifier.fillMaxSize().background(p.background)) {
        TopBar(list.title, onBack = { if (editing) editing = false else nav.back() }, actions = {
            if (editing) IconButton(onClick = { editing = false }) { Icon(Icons.Outlined.Check, t("Concluir")) }
            else {
                IconButton(onClick = { adding = true }) { Icon(Icons.Outlined.Add, t("Adicionar obras")) }
                if (list.items.isNotEmpty()) LayoutToggle(list.grid) { change { it.copy(grid = !it.grid) } }
                IconButton(onClick = { editing = true }, enabled = list.items.isNotEmpty()) { Icon(Icons.Outlined.Edit, t("Reordenar e editar notas")) }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, t("Mais opções")) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text(t("Editar título e descrição")) }, onClick = { menu = false; details = true })
                        DropdownMenuItem({ Text(t("Capa")) }, onClick = { menu = false; coverPicker = true })
                        DropdownMenuItem({ Text(t("Apagar lista"), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirmDelete = true })
                    }
                }
            }
        })
        // Abas como nas listas do Letterboxd: as obras e, quando há, as notas escritas para cada uma.
        var tab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
        val noted = list.items.filter { it.note.isNotBlank() }
        if (noted.isEmpty() && tab == 1) tab = 0
        // Lista misturada: dá para ver só um tipo. A posição no ranking continua a da lista inteira.
        val groups = remember(list.items) { CurationRules.groups(list) }
        var only by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<dev.viko.listaanimes.domain.TitleGroup?>(null) }
        if (only != null && only !in groups) only = null
        val shown = remember(list.items, only) { list.items.withIndex().filter { (_, v) -> only == null || CurationRules.groupOf(v.kind, v.isAdult) == only } }
        val header: @Composable () -> Unit = {
            CuratedHeader(list, CurationRules.progress(list, completed))
            if (noted.isNotEmpty() && !editing) CuratedTabs(tab, listOf(t("Obras"), t("Notas ({0})", noted.size))) { tab = it }
            if (groups.size > 1 && !editing && tab == 0) Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                dev.viko.listaanimes.ui.components.Pill(t("Tudo"), only == null, { only = null })
                groups.forEach { g -> dev.viko.listaanimes.ui.components.Pill(groupLabel(g), only == g, { only = g }) }
            }
        }
        when {
            tab == 1 && !editing -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item(key = "header") { header() }
                itemsIndexed(noted, key = { _, it -> it.mediaId }) { _, it ->
                    ItemRow(it, CurationRules.rank(list, list.items.indexOf(it)), it.mediaId in completed, scores[it.mediaId], Modifier.animateItem().pressable(onClick = { nav.detail(it.mediaId) }, scaleTo = 0.98f))
                }
            }
            list.items.isEmpty() -> Column(Modifier.fillMaxSize()) {
                header()
                EmptyState(t("Esta lista ainda não tem obras."))
                TextButton(onClick = { adding = true }, Modifier.align(Alignment.CenterHorizontally)) { Text(t("Adicionar obras")) }
            }
            editing -> EditableItems(list, scores, header, onCommit = { items -> change { it.copy(items = items) } }, onNote = { noteFor = it }, onRemove = { m -> change { CurationRules.remove(it, m) } })
            list.grid -> {
                // Grade de pôsteres, quatro por linha (cinco em telas largas), só as capas; o número do ranking
                // fica num selo embaixo de cada capa e a obra concluída ganha um visto.
                val screen = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
                val cols = if (screen >= 600) 6 else if (screen >= 420) 5 else 4
                val cell = ((screen - 32 - 8 * (cols - 1)) / cols).dp
                LazyVerticalGrid(
                    GridCells.Fixed(cols), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) { header() }
                    itemsIndexed(shown, key = { _, v -> v.value.mediaId }) { _, (i, it) ->
                        Column(Modifier.animateItem().pressable(onClick = { nav.detail(it.mediaId) }), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.border(1.dp, p.divider, RoundedCornerShape(6.dp))) {
                                Cover(it.cover, cell, placeholder = it.coverColor, adult = it.isAdult)
                                if (it.mediaId in completed) Icon(
                                    Icons.Outlined.Check, t("Concluída"), tint = p.background,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(18.dp).clip(RoundedCornerShape(9.dp)).background(p.accent).padding(2.dp),
                                )
                            }
                            val rank = CurationRules.rank(list, i)
                            val score = scores[it.mediaId]
                            if (rank != null || score != null) Row(
                                Modifier.width(cell).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (rank != null && score != null) Arrangement.SpaceBetween else Arrangement.Center,
                            ) {
                                if (rank != null) Text("$rank", style = Mono.style(12, FontWeight.SemiBold), color = p.textTertiary)
                                if (score != null) ScoreView(score.first, score.second, s.primaryScore, null, ScoreSize.Small)
                            }
                        }
                    }
                }
            }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item(key = "header") { header() }
                itemsIndexed(shown, key = { _, v -> v.value.mediaId }) { _, (i, it) ->
                    ItemRow(it, CurationRules.rank(list, i), it.mediaId in completed, scores[it.mediaId], Modifier.animateItem().pressable(onClick = { nav.detail(it.mediaId) }, scaleTo = 0.98f))
                }
            }
        }
    }

    if (adding) CuratedAddPanel(
        list.items.mapTo(HashSet()) { it.mediaId },
        onToggle = { m -> change { l -> if (l.items.any { it.mediaId == m.id }) CurationRules.remove(l, m.id) else CurationRules.add(l, CurationRules.snapshot(m)) } },
        onDismiss = { adding = false },
    )
    if (details) ListDetailsDialog(list.title, list.description, list.ranked, onDismiss = { details = false }) { title, desc, ranked ->
        change { CurationRules.edit(it, title, desc, ranked) }
    }
    if (coverPicker) ListCoverPicker(
        t("Capa da lista"), coverChoices(list.items, emptyMap()), list.cover != null,
        onPick = { cover -> scope.launch { c.curation.setListCover(id, cover) } }, onDismiss = { coverPicker = false },
    )
    noteFor?.let { item ->
        NoteDialog(CurationRules.title(item, s.titleLanguage), item.note, onDismiss = { noteFor = null }) { note -> change { CurationRules.setNote(it, item.mediaId, note) } }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(t("Apagar \"{0}\"?", list.title)) },
        text = { Text(t("A lista e as notas saem do aparelho. As obras continuam na sua lista do AniList.")) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; scope.launch { c.curation.delete(id); nav.back() } }) { Text(t("Apagar"), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(t("Cancelar")) } },
        containerColor = p.background, shape = RoundedCornerShape(8.dp),
    )
}

/** Capas e banners das obras da lista; banners vêm das obras guardadas no aparelho, quando existem. */
fun coverChoices(items: List<CuratedItem>, banners: Map<Int, String>): List<CoverChoice> =
    items.flatMap { listOfNotNull(banners[it.mediaId]?.let { b -> CoverChoice(b, it.mediaId, wide = true) }, it.cover?.let { u -> CoverChoice(u, it.mediaId, wide = false) }) }
        .distinctBy { it.url }

@Composable
private fun CuratedHeader(list: CuratedList, progress: Pair<Int, Int>) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        // A capa só aparece quando foi escolhida; sem ela a página abre direto no título, como uma lista de verdade.
        if (list.cover != null) ListCoverImage(list.cover, Modifier.fillMaxWidth().aspectRatio(2.6f)) {}
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val anime = list.items.count { it.kind == MediaKind.ANIME }
            val manga = list.items.size - anime
            Text(
                listOfNotNull(
                    t("{0} obras", list.items.size),
                    t("{0} animes", anime).takeIf { anime > 0 && manga > 0 }, t("{0} mangás", manga).takeIf { anime > 0 && manga > 0 },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium, color = p.textTertiary,
            )
            Text(list.title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            if (list.description.isNotBlank()) MarkdownView(list.description)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (list.ranked) Text(
                    t("Ranking"), style = MaterialTheme.typography.labelMedium, color = p.textSecondary,
                    modifier = Modifier.panel(6.dp).padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.weight(1f))
                // Quanto da lista você já concluiu, como o "visto" das listas de filmes.
                if (progress.second > 0) {
                    Icon(Icons.Outlined.Visibility, t("Concluídas"), tint = p.accent, modifier = Modifier.size(16.dp))
                    Text(
                        "${progress.first * 100 / progress.second}%", style = Mono.style(13, FontWeight.SemiBold), color = p.accent,
                        modifier = Modifier.semantics { contentDescription = t("{0} de {1} concluídas", progress.first, progress.second) },
                    )
                }
            }
        }
    }
}

/** Abas de texto com a linha da cor de destaque embaixo da escolhida. */
@Composable
private fun CuratedTabs(selected: Int, labels: List<String>, onSelect: (Int) -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                Column(Modifier.weight(1f).pressable(onClick = { onSelect(i) }), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = if (on) p.text else p.textSecondary, modifier = Modifier.padding(vertical = 10.dp))
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) p.accent else androidx.compose.ui.graphics.Color.Transparent))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
    }
}

@Composable
private fun RankBadge(n: Int, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    Text(
        "$n", style = Mono.style(13, FontWeight.SemiBold), color = p.background,
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(p.accent).padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
private fun ItemRow(item: CuratedItem, rank: Int?, done: Boolean, score: Pair<Int, Int?>?, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null, leading: (@Composable () -> Unit)? = null) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        leading?.invoke()
        if (rank != null) Text("$rank", style = Mono.style(18, FontWeight.SemiBold), color = p.textTertiary, modifier = Modifier.width(36.dp))
        Cover(item.cover, 52.dp, placeholder = item.coverColor, adult = item.isAdult)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(CurationRules.title(item, s.titleLanguage), style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(if (item.kind == MediaKind.ANIME) t("Anime") else t("Mangá"), item.format?.let { Labels.format(it) }, if (done) t("concluída") else null).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall, color = if (done) p.accent else p.textSecondary,
            )
            if (item.note.isNotBlank()) Text(
                item.note, style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic), color = p.textSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            // Com os botões de edição à direita, a nota fica embaixo do título para ele não espremer.
            if (score != null && trailing != null) Box(Modifier.padding(top = 4.dp)) { ScoreView(score.first, score.second, s.primaryScore, null, ScoreSize.Small) }
        }
        if (score != null && trailing == null) Box(Modifier.padding(start = 12.dp)) { ScoreView(score.first, score.second, s.primaryScore, null, ScoreSize.Small) }
        trailing?.invoke()
    }
}

/**
 * Modo de edição: arrastar pela alça para reordenar (a ordem nova é gravada ao soltar), nota por obra e remover.
 * Leitores de tela têm "mover para cima/baixo" em cada linha.
 */
@Composable
private fun EditableItems(
    list: CuratedList, scores: Map<Int, Pair<Int, Int?>>, header: @Composable () -> Unit,
    onCommit: (List<CuratedItem>) -> Unit, onNote: (CuratedItem) -> Unit, onRemove: (Int) -> Unit,
) {
    val p = AppTheme.palette
    val state = rememberLazyListState()
    var items by remember { mutableStateOf(list.items) }
    fun moveTo(from: Int, to: Int) {
        if (from !in items.indices || to !in items.indices) return
        items = items.toMutableList().apply { add(to, removeAt(from)) }
    }
    val drag = rememberDragListState(state, firstItem = 1, onMove = ::moveTo)
    // Obra tirada ou nota escrita: vale a lista gravada, menos com uma linha na mão.
    LaunchedEffect(list.items) { if (drag.dragging == null) items = list.items }
    LazyColumn(state = state, modifier = Modifier.fillMaxSize().dragToReorder(drag, handle = 56.dp, onMove = ::moveTo, onDrop = { onCommit(items) }), contentPadding = PaddingValues(bottom = 32.dp)) {
        item(key = "header") { header() }
        itemsIndexed(items, key = { _, it -> it.mediaId }) { i, item ->
            val isDragged = drag.dragging == item.mediaId
            ItemRow(
                item, if (list.ranked) i + 1 else null, done = false, score = scores[item.mediaId],
                modifier = Modifier
                    .then(if (isDragged) Modifier.zIndex(1f).graphicsLayer { translationY = drag.offset(item.mediaId); shadowElevation = 12f } else Modifier.animateItem())
                    .background(if (isDragged) p.surfaceSolid else if (p.backdrop != null) androidx.compose.ui.graphics.Color.Transparent else p.background)
                    .semantics {
                        customActions = listOfNotNull(
                            if (i > 0) CustomAccessibilityAction(t("Mover para cima")) { moveTo(i, i - 1); onCommit(items); true } else null,
                            if (i < items.lastIndex) CustomAccessibilityAction(t("Mover para baixo")) { moveTo(i, i + 1); onCommit(items); true } else null,
                        )
                    },
                leading = { Icon(Icons.Outlined.DragHandle, t("Arrastar para reordenar"), tint = p.textTertiary, modifier = Modifier.size(40.dp).padding(8.dp)) },
                trailing = {
                    IconButton(onClick = { onNote(item) }) { Icon(Icons.Outlined.EditNote, t("Nota")) }
                    IconButton(onClick = { onRemove(item.mediaId) }) { Icon(Icons.Outlined.Close, t("Tirar da lista")) }
                },
            )
        }
    }
}

@Composable
fun ListDetailsDialog(title: String, description: String, ranked: Boolean, new: Boolean = false, onDismiss: () -> Unit, onSave: (String, String, Boolean) -> Unit) {
    val p = AppTheme.palette
    var t1 by remember { mutableStateOf(title) }
    var d1 by remember { mutableStateOf(description) }
    var r1 by remember { mutableStateOf(ranked) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (new) t("Nova lista") else t("Editar lista")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(t1, { t1 = it.take(CurationRules.TITLE_MAX) }, label = { Text(t("Título")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    d1, { d1 = it.take(CurationRules.DESCRIPTION_MAX) }, label = { Text(t("Descrição")) },
                    supportingText = { Text(t("Aceita **negrito**, _itálico_ e links. {0}/{1}", d1.length, CurationRules.DESCRIPTION_MAX)) },
                    minLines = 3, maxLines = 8, modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(t("Ranking"), style = MaterialTheme.typography.bodyLarge)
                        Text(t("Numera as obras na ordem da lista"), style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                    }
                    Switch(r1, { r1 = it })
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(t1, d1, r1); onDismiss() }, enabled = t1.isNotBlank()) { Text(if (new) t("Criar") else t("Salvar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
        containerColor = p.background, shape = RoundedCornerShape(8.dp),
    )
}

@Composable
private fun NoteDialog(title: String, note: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var n by remember { mutableStateOf(note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            OutlinedTextField(
                n, { n = it.take(CurationRules.NOTE_MAX) }, label = { Text(t("Nota sobre esta obra")) },
                supportingText = { Text("${n.length}/${CurationRules.NOTE_MAX}") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSave(n); onDismiss() }) { Text(t("Salvar")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
        containerColor = AppTheme.palette.background, shape = RoundedCornerShape(8.dp),
    )
}
