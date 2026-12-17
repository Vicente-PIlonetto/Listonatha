package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.domain.Heatmap
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import java.time.LocalDate

/** Só uma busca do histórico por abertura do app, mesmo abrindo o perfil várias vezes. */
private object HeatSession { var refreshed = false }

/**
 * Dias do mapa de calor de um perfil. No meu perfil: episódios vistos por dia (histórico de atividades);
 * nos outros: atividades por dia (AniList). null enquanto carrega.
 */
@Composable
fun rememberHeatDays(userId: Int, mine: Boolean): Map<LocalDate, Int>? {
    val c = LocalContainer.current
    var days by remember(userId) { mutableStateOf<Map<LocalDate, Int>?>(null) }
    LaunchedEffect(userId, mine) {
        if (mine) {
            days = runCatching { c.activityHistory.episodesPerDay() }.getOrNull()
            if (!HeatSession.refreshed) {
                // Baixa o que falta do último ano (o que já veio fica salvo) e refaz a conta.
                runCatching { c.activityHistory.refresh(LocalDate.now().year - 1) }.onSuccess { HeatSession.refreshed = true }
                days = runCatching { c.activityHistory.episodesPerDay() }.getOrNull() ?: days
            }
        } else days = runCatching { c.social.activityHeat(userId) }.getOrNull() ?: emptyMap()
    }
    return days
}

/** Mapa de calor do último ano, no jeito dos commits do GitHub. */
@Composable
fun ProfileHeatmap(days: Map<LocalDate, Int>, mine: Boolean, modifier: Modifier = Modifier) {
    val today = remember { LocalDate.now() }
    val from = Heatmap.firstDayShown(today)
    val shown = days.filterKeys { !it.isBefore(from) && !it.isAfter(today) }
    val total = shown.values.sum()
    Heatmap(shown, today, if (mine) t("{0} episódios no último ano", total) else t("{0} atividades no último ano", total), modifier)
}

@Composable
private fun Heatmap(days: Map<LocalDate, Int>, today: LocalDate, title: String, modifier: Modifier) {
    val p = AppTheme.palette
    val weeks = remember(today) { Heatmap.weeks(today) }
    val max = days.values.maxOrNull() ?: 0
    val shades = listOf(p.surfaceAlt, p.accent.copy(alpha = 0.3f), p.accent.copy(alpha = 0.5f), p.accent.copy(alpha = 0.75f), p.accent)
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = p.text, modifier = Modifier.padding(bottom = 8.dp))
        // 53 colunas × 7 linhas ocupando a largura toda.
        Canvas(Modifier.fillMaxWidth().aspectRatio(Heatmap.WEEKS / 7f)) {
            val cell = size.width / Heatmap.WEEKS
            val gap = cell * 0.18f
            val r = CornerRadius(cell * 0.2f)
            weeks.forEachIndexed { w, col ->
                col.forEachIndexed { dow, day ->
                    if (day == null) return@forEachIndexed
                    val lv = Heatmap.level(days[day] ?: 0, max)
                    drawRoundRect(shades[lv], Offset(w * cell, dow * cell), Size(cell - gap, cell - gap), r)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(t("Menos"), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
            shades.forEach { s ->
                Spacer(Modifier.width(4.dp))
                Box(Modifier.size(14.dp).clip(RoundedCornerShape(3.dp)).background(s))
            }
            Spacer(Modifier.width(6.dp))
            Text(t("Mais"), style = MaterialTheme.typography.labelMedium, color = p.textSecondary)
        }
    }
}
