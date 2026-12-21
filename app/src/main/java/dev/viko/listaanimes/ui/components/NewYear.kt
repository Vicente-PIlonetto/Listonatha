package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Feliz ano novo: na primeira abertura entre 1º e 7 de janeiro (uma vez por ano) ou na hora da virada,
 * se o app estiver aberto à meia-noite. Fica na raiz do app, por cima de qualquer tela.
 */
@Composable
fun NewYearWatcher() {
    val c = dev.viko.listaanimes.ui.nav.LocalContainer.current
    var show by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDate.now()
            if (now.monthValue == 1 && now.dayOfMonth <= 7 && c.settings.newYearSeen() < now.year) {
                c.settings.setNewYearSeen(now.year)
                show = now.year
                return@LaunchedEffect
            }
            // Dorme até a próxima meia-noite: se o ano virar com o app aberto, a festa começa na hora.
            val next = now.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            delay((next - System.currentTimeMillis()).coerceAtLeast(1_000) + 500)
        }
    }
    show?.let { year -> NewYearShow(year) { show = null } }
}

private val FIREWORK_COLORS = listOf(
    Color(0xFFFFD166), Color(0xFFFF6B9A), Color(0xFF5CE1E6), Color(0xFF7BE07B), Color(0xFFB59CFF), Color(0xFFFF9F5A),
)

/** Um fogo: sobe de [x] até a altura [y] e estoura no tempo [at] (segundos dentro do ciclo). */
private data class Burst(val at: Float, val x: Float, val y: Float, val color: Color, val seed: Int)

private val BURSTS = listOf(
    Burst(0.2f, 0.25f, 0.28f, FIREWORK_COLORS[0], 1), Burst(0.7f, 0.72f, 0.22f, FIREWORK_COLORS[1], 2),
    Burst(1.3f, 0.5f, 0.16f, FIREWORK_COLORS[2], 3), Burst(1.9f, 0.18f, 0.42f, FIREWORK_COLORS[3], 4),
    Burst(2.4f, 0.82f, 0.38f, FIREWORK_COLORS[4], 5), Burst(3.0f, 0.4f, 0.3f, FIREWORK_COLORS[5], 6),
    Burst(3.5f, 0.64f, 0.12f, FIREWORK_COLORS[0], 7), Burst(4.0f, 0.3f, 0.2f, FIREWORK_COLORS[2], 8),
)
private const val CYCLE = 4.8f
private const val RISE = 0.55f
private const val LIFE = 1.5f
private const val SPARKS = 34

@Composable
fun NewYearShow(year: Int, onDone: () -> Unit) {
    val p = AppTheme.palette
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    var time by remember { mutableFloatStateOf(if (still) 1.2f else 0f) }
    val pop = remember { Animatable(if (still) 1f else 0.6f) }
    LaunchedEffect(Unit) {
        if (still) { delay(4_000); onDone(); return@LaunchedEffect }
        kotlinx.coroutines.coroutineScope {
            launch { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 180f)) }
            val start = withFrameNanos { it }
            while (time < 9f) withFrameNanos { time = (it - start) / 1e9f }
        }
        onDone()
    }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().background(p.background.copy(alpha = 0.94f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val tc = if (still) 1.2f else time % CYCLE
                val spark = 3.dp.toPx()
                val reach = size.minDimension * 0.28f
                for (b in BURSTS) {
                    val center = Offset(size.width * b.x, size.height * b.y)
                    val age = tc - b.at
                    if (!still && age in -RISE..0f) {
                        // Foguete subindo, com um rastro curto.
                        val k = 1f + age / RISE
                        val pos = Offset(center.x, size.height - (size.height - center.y) * k)
                        drawCircle(b.color, spark * 0.9f, pos)
                        drawLine(b.color.copy(alpha = 0.4f), pos, pos.copy(y = pos.y + 26.dp.toPx()), spark * 0.6f)
                    }
                    if (age < 0f || age > LIFE) continue
                    val k = age / LIFE
                    val fade = (1f - k) * (1f - k)
                    val spread = reach * (1f - (1f - k) * (1f - k) * (1f - k)) // sai rápido e freia
                    val fall = 60.dp.toPx() * k * k
                    for (i in 0 until SPARKS) {
                        val a = (i * 2 * PI / SPARKS + b.seed).toFloat()
                        val v = 0.7f + 0.3f * ((i * 37 + b.seed * 11) % 10) / 10f
                        val pos = Offset(center.x + cos(a) * spread * v, center.y + sin(a) * spread * v + fall)
                        drawCircle(b.color.copy(alpha = fade), spark * (1f - k * 0.5f), pos)
                    }
                    if (k < 0.25f) drawCircle(Color.White.copy(alpha = (1f - k * 4f) * 0.7f), reach * 0.12f, center)
                }
            }
            Column(
                Modifier.padding(32.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CatLoader(size = 64.dp, tint = p.accent)
                Spacer(Modifier.height(18.dp))
                Text(t("Feliz ano novo!"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold, color = p.text, textAlign = TextAlign.Center)
                Text(year.toString(), fontSize = 76.sp, fontWeight = FontWeight.Black, color = p.accent, textAlign = TextAlign.Center)
                Text(t("Que {0} venha cheio de boas obras.", year), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))
                Text(t("Toque para fechar"), style = MaterialTheme.typography.labelMedium, color = p.textTertiary)
            }
        }
    }
}
