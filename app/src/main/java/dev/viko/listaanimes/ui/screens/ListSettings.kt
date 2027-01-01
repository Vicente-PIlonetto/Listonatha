package dev.viko.listaanimes.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.data.db.EntryWithMedia
import dev.viko.listaanimes.data.settings.Settings
import dev.viko.listaanimes.domain.CurationRules
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.Media
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.PreviewPicks
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.StatusIcon
import dev.viko.listaanimes.ui.components.panel
import dev.viko.listaanimes.ui.components.themeShape
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import dev.viko.listaanimes.ui.theme.statusColor

/** Prévia com obras da própria lista; muda na hora com a grade, a nota e o idioma dos títulos. */
@Composable
internal fun ListPreview(s: Settings, onGrid: (Boolean) -> Unit) {
    val p = AppTheme.palette
    val sample = rememberSample()
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        if (sample.isNotEmpty()) Crossfade(s.gridLayout, label = "previa", modifier = Modifier.fillMaxWidth().panel(8.dp)) { grid ->
            Box(Modifier.fillMaxWidth().height(232.dp).padding(14.dp), contentAlignment = Alignment.CenterStart) {
                if (grid) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    sample.forEach { e ->
                        Column(Modifier.width(92.dp)) {
                            PreviewCover(e.media!!, 92)
                            Text(e.media.title(s.titleLanguage), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                            if (s.gridScore) Box(Modifier.padding(top = 4.dp)) { PreviewScore(e, s) }
                        }
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    sample.forEach { e ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PreviewCover(e.media!!, 40)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(e.media.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${e.entry.progress}/${e.media.total ?: "?"}", style = Mono.style(12), color = p.textTertiary)
                            }
                            PreviewScore(e, s)
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            LayoutTile(t("Grade"), Icons.Outlined.GridView, s.gridLayout, Modifier.weight(1f)) { onGrid(true) }
            LayoutTile(t("Lista"), Icons.AutoMirrored.Outlined.ViewList, !s.gridLayout, Modifier.weight(1f)) { onGrid(false) }
        }
    }
}

@Composable
private fun rememberSample(): List<EntryWithMedia> {
    val c = LocalContainer.current
    val flow = remember(c) { c.lists.observe(MediaKind.ANIME) }
    val all by flow.collectAsStateWithLifecycle(initialValue = emptyList())
    return remember(all) { PreviewPicks.titles(all, { it.media }, { it.entry.status }, { it.entry.scoreRaw }) }
}

@Composable
private fun PreviewCover(m: Media, width: Int) = Cover(m.coverMedium ?: m.coverLarge, width.dp, placeholder = m.coverColor)

@Composable
private fun PreviewScore(e: EntryWithMedia, s: Settings) {
    if (e.entry.scoreRaw > 0) ScoreView(e.entry.scoreRaw, null, s.primaryScore, null, ScoreSize.Normal)
    else Text(t("Dar nota"), style = MaterialTheme.typography.labelSmall, color = AppTheme.palette.textTertiary)
}

@Composable
private fun LayoutTile(label: String, icon: ImageVector, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = AppTheme.palette
    val shape = themeShape(6.dp)
    Row(
        modifier.clip(shape).background(if (on) p.accent.copy(alpha = 0.14f) else p.surfaceAlt)
            .border(1.5.dp, if (on) p.accent else androidx.compose.ui.graphics.Color.Transparent, shape)
            .clickable(role = Role.RadioButton, onClick = onClick).semantics { selected = on }
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (on) p.accent else p.textSecondary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (on) p.text else p.textSecondary)
    }
}

/** Cada idioma com um título da própria lista escrito nele: dá para escolher sem saber o que é "romaji". */
@Composable
internal fun TitleLanguagePicker(selected: TitleLanguage, sample: Media? = null, onSelect: (TitleLanguage) -> Unit) {
    val p = AppTheme.palette
    val c = LocalContainer.current
    val flow = remember(c) { c.lists.observe(MediaKind.ANIME) }
    val all by flow.collectAsStateWithLifecycle(initialValue = emptyList())
    val example = remember(all, sample) { sample ?: PreviewPicks.example(all.mapNotNull { it.media }) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TitleLanguage.entries.forEach { l ->
            val on = l == selected
            val shape = themeShape(6.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(if (on) p.accent.copy(alpha = 0.14f) else p.surfaceAlt)
                    .border(1.5.dp, if (on) p.accent else androidx.compose.ui.graphics.Color.Transparent, shape)
                    .clickable(role = Role.RadioButton) { onSelect(l) }.semantics { this.selected = on }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(l.label, style = if (example == null) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium, color = if (on) p.accent else p.textSecondary)
                    if (example != null) Text(example.title(l), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (on) Icon(Icons.Filled.Check, null, tint = p.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private val ROW = 58.dp

/**
 * Ordem das categorias: arrastar pela alça, e o olho diz se vira aba no Início (pelo menos uma fica).
 * O gesto fica no bloco inteiro, não na linha, que muda de lugar no meio do arraste.
 */
@Composable
internal fun StatusOrderEditor(
    order: List<ListStatus>, hidden: Set<ListStatus>,
    onOrder: (List<ListStatus>) -> Unit, onHidden: (Set<ListStatus>) -> Unit,
) {
    val p = AppTheme.palette
    var items by remember(order) { mutableStateOf(order) }
    var held by remember { mutableStateOf<ListStatus?>(null) }
    var top by remember { mutableFloatStateOf(0f) }
    val commit by rememberUpdatedState(onOrder)
    val shown = items.count { it !in hidden }
    Text(
        t("Arraste para mudar a ordem. O olho mostra ou esconde a aba no Início."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 8.dp),
    )
    Box(
        Modifier.fillMaxWidth().height(ROW * items.size).pointerInput(Unit) {
            val row = ROW.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.position.x > 60.dp.toPx()) return@awaitEachGesture
                val at = (down.position.y / row).toInt().coerceIn(items.indices)
                down.consume()
                held = items[at]; top = at * row
                try {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        top = (top + e.position.y - e.previousPosition.y).coerceIn(0f, row * items.lastIndex)
                        e.consume()
                        if (!e.pressed) break
                        val from = items.indexOf(held)
                        val to = CurationRules.slot(top, row, items.size)
                        if (to != from) items = items.toMutableList().apply { add(to, removeAt(from)) }
                    }
                } finally {
                    held = null
                    commit(items)
                }
            }
        },
    ) {
        items.forEachIndexed { i, st ->
            key(st) {
                val mine = held == st
                val rest by animateFloatAsState(i.toFloat(), label = "ordem")
                val onHome = st !in hidden
                val color = statusColor(st)
                val anime = st.label(MediaKind.ANIME)
                val manga = st.label(MediaKind.MANGA)
                fun move(to: Int): Boolean { commit(items.toMutableList().apply { add(to, removeAt(i)) }); return true }
                Row(
                    Modifier.fillMaxWidth().height(ROW).zIndex(if (mine) 1f else 0f)
                        .graphicsLayer { translationY = if (mine) top else rest * ROW.toPx(); if (mine) { scaleX = 1.02f; scaleY = 1.02f } }
                        .padding(horizontal = 20.dp, vertical = 3.dp).clip(themeShape(6.dp)).background(if (mine) p.surfaceSolid else p.surfaceAlt)
                        .semantics {
                            customActions = listOfNotNull(
                                if (i > 0) CustomAccessibilityAction(t("Mover para cima")) { move(i - 1) } else null,
                                if (i < items.lastIndex) CustomAccessibilityAction(t("Mover para baixo")) { move(i + 1) } else null,
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.DragHandle, t("Arrastar para reordenar"), tint = if (mine) p.accent else p.textTertiary, modifier = Modifier.padding(horizontal = 10.dp).size(20.dp))
                    Row(Modifier.weight(1f).alpha(if (onHome) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(32.dp).clip(themeShape(6.dp)).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) { StatusIcon(st, MediaKind.ANIME, color, 18.dp) }
                        Spacer(Modifier.width(12.dp))
                        Text(if (anime == manga) anime else "$anime / $manga", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onHidden(if (onHome) hidden + st else hidden - st) }, enabled = !onHome || shown > 1) {
                        Icon(
                            if (onHome) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff, if (onHome) t("Esconder do Início") else t("Mostrar no Início"),
                            tint = if (!onHome) p.textTertiary else if (shown > 1) p.accent else p.divider, modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
