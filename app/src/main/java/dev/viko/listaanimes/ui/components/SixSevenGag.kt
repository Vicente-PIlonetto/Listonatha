package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.viko.listaanimes.domain.Egg
import dev.viko.listaanimes.domain.SixSeven
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.launch

/**
 * Envolve a nota média do AniList. Com 67%, contar 6 toques seguidos solta o "6 7"; com qualquer outra
 * nota não muda nada (nem vira botão).
 */
@Composable
fun SixSevenTarget(averageScore: Int?, content: @Composable () -> Unit) {
    if (!SixSeven.isTarget(averageScore)) { content(); return }
    val c = LocalContainer.current
    val scope = rememberCoroutineScope()
    val counter = remember { SixSeven.Counter() }
    var show by remember { mutableStateOf(false) }
    Box(
        Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            if (counter.tap(System.currentTimeMillis())) {
                show = true
                scope.launch { c.settings.foundEgg(Egg.SIX_SEVEN) }
            }
        },
    ) { content() }
    if (show) SixSevenGag { show = false }
}

/** As duas mãos sobem e descem alternadas embaixo de um 6 e um 7 grandes. Some sozinho ou com um toque. */
@Composable
internal fun SixSevenGag(onDone: () -> Unit) {
    val p = AppTheme.palette
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(if (still) 1_800 else 2_800); onDone() }
    val wave by if (still) remember { mutableStateOf(0f) } else rememberInfiniteTransition(label = "67").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(260, easing = LinearEasing), RepeatMode.Reverse), label = "maos",
    )
    val amp = with(LocalDensity.current) { 28.dp.toPx() }
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDone),
            contentAlignment = Alignment.Center,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) {
                listOf("6" to 1f, "7" to -1f).forEach { (n, dir) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer { translationY = wave * dir * amp },
                    ) {
                        // Quem está em cima fica com a cor de destaque.
                        val up = wave * dir < 0
                        Text(n, style = Mono.style(120, FontWeight.Bold), color = if (up || still) p.accent else p.text)
                        Icon(
                            Icons.Filled.PanTool, null, tint = p.text,
                            modifier = Modifier.size(72.dp).graphicsLayer { rotationZ = if (dir > 0) -12f else 12f; scaleX = dir },
                        )
                    }
                }
            }
        }
    }
}
