package dev.viko.listaanimes.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.DemoEntry
import dev.viko.listaanimes.domain.DemoTask
import dev.viko.listaanimes.domain.ListStatus
import dev.viko.listaanimes.domain.MediaKind
import dev.viko.listaanimes.domain.OnboardingDemo
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.Cover
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.PlusOneButton
import dev.viko.listaanimes.ui.components.ScorePickerSheet
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.panel
import dev.viko.listaanimes.ui.components.pressable
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import dev.viko.listaanimes.ui.theme.statusColor

/** O que a pessoa já fez na miniatura. Vive só enquanto os primeiros passos estão abertos. */
class DemoState {
    val entries = mutableStateListOf<DemoEntry>().apply { addAll(OnboardingDemo.entries) }
    var done by mutableStateOf(emptySet<DemoTask>())
        private set

    fun change(i: Int, task: DemoTask, f: (DemoEntry) -> DemoEntry) { entries[i] = f(entries[i]); done = done + task }
}

/**
 * O app em miniatura, com as peças de verdade (capa, +1, nota) e obras de exemplo: responde aos mesmos gestos
 * e acompanha tema, texto e formato da lista. Nada do que acontece aqui sai do aparelho.
 */
@Composable
internal fun MiniApp(state: DemoState, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    val s = LocalSettings.current
    var menuFor by remember { mutableIntStateOf(-1) }
    var scoreFor by remember { mutableIntStateOf(-1) }
    Column(modifier.fillMaxWidth().border(1.dp, p.divider, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(p.background).animateContentSize()) {
        Text(t("Minha lista"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 8.dp))
        Crossfade(s.gridLayout, label = "miniatura") { grid ->
            if (grid) Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                state.entries.forEachIndexed { i, e ->
                    Column(Modifier.weight(1f)) {
                        Box {
                            DemoCover(e, 84) { menuFor = i }
                            StatusMenu(menuFor == i, { menuFor = -1 }, onScore = { menuFor = -1; scoreFor = i }) { st -> menuFor = -1; state.change(i, DemoTask.HOLD) { OnboardingDemo.withStatus(it, st) } }
                        }
                        Text(e.media.title(s.titleLanguage), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                        Score(e) { scoreFor = i }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${e.progress}/${e.media.episodes}", style = Mono.style(11), color = statusColor(e.status), maxLines = 1, modifier = Modifier.weight(1f))
                            Plus(e) { state.change(i, DemoTask.PLUS) { _ -> it } }
                        }
                    }
                }
            } else Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.entries.forEachIndexed { i, e ->
                    Row(Modifier.fillMaxWidth().panel(8.dp).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box {
                            DemoCover(e, 36) { menuFor = i }
                            StatusMenu(menuFor == i, { menuFor = -1 }, onScore = { menuFor = -1; scoreFor = i }) { st -> menuFor = -1; state.change(i, DemoTask.HOLD) { OnboardingDemo.withStatus(it, st) } }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(e.media.title(s.titleLanguage), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${e.progress}/${e.media.episodes}", style = Mono.style(11), color = statusColor(e.status))
                                Spacer(Modifier.width(10.dp))
                                Score(e) { scoreFor = i }
                            }
                        }
                        Plus(e) { state.change(i, DemoTask.PLUS) { _ -> it } }
                    }
                }
            }
        }
        // A barra de baixo é só desenho: leva o olho para onde as abas ficam no app.
        Row(Modifier.fillMaxWidth().padding(top = 10.dp).background(p.surfaceAlt.copy(alpha = 0.5f)).padding(vertical = 9.dp).clearAndSetSemantics { }, horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(Icons.Outlined.Home, Icons.Outlined.CalendarMonth, Icons.Outlined.Explore, Icons.Outlined.Forum, Icons.Outlined.Person).forEachIndexed { i, icon ->
                Icon(icon, null, tint = if (i == 0) p.accent else p.textTertiary, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (scoreFor >= 0) ScorePickerSheet(
        state.entries[scoreFor].score, null, s.primaryScore, onDismiss = { scoreFor = -1 },
        onSave = { v -> state.change(scoreFor, DemoTask.SCORE) { it.copy(score = v.raw) }; scoreFor = -1 },
    )
}

@Composable
private fun DemoCover(e: DemoEntry, width: Int, onMenu: () -> Unit) = Box(Modifier.pressable(onClick = onMenu, onLongClick = onMenu)) {
    Cover(e.media.coverMedium, width.dp, placeholder = e.media.coverColor)
}

@Composable
private fun Plus(e: DemoEntry, onChange: (DemoEntry) -> Unit) {
    val total = e.media.episodes
    PlusOneButton(
        enabled = total == null || e.progress < total, current = e.progress, total = total, unit = t("Episódios"),
        onIncrement = { onChange(OnboardingDemo.plusOne(e)) },
        onSet = { n -> onChange(e.copy(progress = n, status = if (n == total) ListStatus.COMPLETED else ListStatus.CURRENT)) },
    )
}

@Composable
private fun Score(e: DemoEntry, onClick: () -> Unit) {
    val s = LocalSettings.current
    Box(Modifier.clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick).padding(vertical = 4.dp)) {
        if (e.score > 0) ScoreView(e.score, null, s.primaryScore, null, ScoreSize.Small)
        else Text(t("Dar nota"), style = MaterialTheme.typography.labelSmall, color = AppTheme.palette.accent)
    }
}

@Composable
private fun StatusMenu(open: Boolean, onDismiss: () -> Unit, onScore: () -> Unit, onPick: (ListStatus) -> Unit) = DropdownMenu(open, onDismiss) {
    listOf(ListStatus.CURRENT, ListStatus.PLANNING, ListStatus.PAUSED, ListStatus.COMPLETED).forEach { st ->
        DropdownMenuItem({ Text(st.label(MediaKind.ANIME)) }, onClick = { onPick(st) })
    }
    DropdownMenuItem({ Text(t("Dar nota")) }, onClick = onScore)
}

/** O que experimentar na miniatura; cada gesto feito ganha um visto. */
@Composable
internal fun DemoTasks(done: Set<DemoTask>) {
    val p = AppTheme.palette
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DemoTask.entries.forEach { task ->
            val ok = task in done
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).then(if (ok) Modifier.background(p.accent) else Modifier.border(1.5.dp, p.divider, CircleShape)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ok) Icon(Icons.Outlined.Check, t("Feito"), tint = p.background, modifier = Modifier.size(18.dp))
                    else Text("${task.ordinal + 1}", style = Mono.style(12, FontWeight.SemiBold), color = p.textSecondary)
                }
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        when (task) { DemoTask.PLUS -> t("Toque em +1"); DemoTask.HOLD -> t("Segure uma capa"); DemoTask.SCORE -> t("Dê uma nota") },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        when (task) {
                            DemoTask.PLUS -> t("Marca o próximo episódio. No último, a obra vira completa.")
                            DemoTask.HOLD -> t("Mude o status sem abrir a obra.")
                            DemoTask.SCORE -> t("Letras, estrelas, carinhas ou números: o formato você escolhe depois.")
                        },
                        style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                    )
                }
            }
        }
        if (done.size == DemoTask.entries.size) Text(t("É isso! Agora é só entrar com a sua conta do AniList."), style = MaterialTheme.typography.bodyMedium, color = p.accent)
        Spacer(Modifier.height(8.dp))
    }
}
