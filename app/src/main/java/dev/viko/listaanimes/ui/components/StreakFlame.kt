package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.domain.Achievements
import dev.viko.listaanimes.domain.FlameTier
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import java.time.LocalDate

/**
 * Chaminha de dias seguidos assistindo (como a do Duolingo), no topo do Início.
 * A cor muda com a sequência: laranja, vermelho, roxo, azul. Apagada (cinza) quando zera.
 */
@Composable
fun StreakFlame() {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val lastSync by c.settings.lastSync.collectAsStateWithLifecycle(initialValue = 0L)
    var days by remember { mutableStateOf<Map<LocalDate, Int>?>(null) }
    LaunchedEffect(lastSync) { days = runCatching { c.activityHistory.episodesPerDay() }.getOrNull() }
    val d = days ?: return
    val today = LocalDate.now()
    val current = Achievements.currentStreak(d, today)
    val best = Achievements.longestStreak(d)
    val tier = FlameTier.of(current)
    var open by remember { mutableStateOf(false) }

    // Dois pulsos quando aparece ou quando a sequência muda. Depois a chama tremula em rajadas curtas
    // com pausas: animar sem parar fazia o Início redesenhar 60 vezes por segundo e travava o resto.
    // Entre as rajadas não há quadro nenhum, e os valores só são lidos no graphicsLayer (sem recompor).
    val pulse = remember { androidx.compose.animation.core.Animatable(1f) }
    val flick = remember { androidx.compose.animation.core.Animatable(0f) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val still = remember { reducedMotion(ctx) }
    LaunchedEffect(current) {
        if (current <= 0 || still) return@LaunchedEffect
        repeat(2) { pulse.animateTo(1.12f, tween(260)); pulse.animateTo(1f, tween(320)) }
        val rnd = kotlin.random.Random(current)
        while (true) {
            kotlinx.coroutines.delay(2200L + rnd.nextLong(1800))
            // Uma rajada: a chama estica e balança para os lados algumas vezes e volta ao lugar.
            repeat(3) { i ->
                flick.animateTo(if (i % 2 == 0) 1f else -1f, tween(110))
            }
            flick.animateTo(0f, tween(160))
        }
    }
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable { open = true }.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Flame(tier, 22.dp, Modifier.graphicsLayer {
            val f = flick.value
            // Presa pela base, como chama de verdade: estica para cima e inclina um pouco.
            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f)
            scaleX = pulse.value * (1f - kotlin.math.abs(f) * 0.04f)
            scaleY = pulse.value * (1f + kotlin.math.abs(f) * 0.10f)
            rotationZ = f * 5f
        })
        Spacer(Modifier.width(3.dp))
        Text("$current", style = Mono.style(15, androidx.compose.ui.text.font.FontWeight.SemiBold), color = if (current > 0) Color(tier.color) else p.textTertiary)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        confirmButton = { TextButton(onClick = { open = false }) { Text(t("Fechar")) } },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Flame(tier, 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(if (current == 1) t("1 dia seguido") else t("{0} dias seguidos", current))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (current == 0) t("Veja um episódio hoje para acender a chama.")
                    else t("Veja pelo menos um episódio por dia para não apagar."),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(t("Recorde: {0} dias", best), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
                // As cores da chama e quando cada uma aparece.
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlameTier.entries.drop(1).forEach { ft ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Flame(ft, 22.dp)
                            Text("${ft.minDays}+", style = Mono.style(11), color = if (ft == tier) p.text else p.textTertiary)
                        }
                    }
                }
            }
        },
        containerColor = p.background,
        shape = RoundedCornerShape(12.dp),
    )
}

@Composable
private fun Flame(tier: FlameTier, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (tier != FlameTier.OFF) Box(
            Modifier.size(size * 0.8f).clip(CircleShape)
                .background(Brush.radialGradient(listOf(Color(tier.glow).copy(alpha = 0.45f), Color.Transparent))),
        )
        Icon(Icons.Filled.LocalFireDepartment, null, tint = Color(tier.color), modifier = Modifier.size(size))
    }
}
