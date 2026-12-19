package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.R
import kotlin.math.cos
import kotlin.math.sin

/**
 * Carregamento da Pernida (Bleach): a mão parada com um olho na palma e duas íris amarelo-claras em órbita,
 * sempre opostas, uma volta a cada 1,2 s. Uma imagem estática e as íris desenhadas por cima. [animate] = false
 * com animações reduzidas (as íris ficam paradas). Some da composição quando o carregamento acaba.
 */
@Composable
fun PernidaLoader(modifier: Modifier = Modifier, size: Dp = 72.dp, animate: Boolean = true) {
    val hand = painterResource(R.drawable.pernida_mao)
    val eye = painterResource(R.drawable.pernida_iris)
    val phase = if (animate) {
        val loop = rememberInfiniteTransition(label = "Pernida")
        loop.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "Orbit")
    } else null
    Canvas(modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }) {
        val side = size.toPx().coerceAtMost(this.size.minDimension)
        val u = side / 1024f
        val angle = (phase?.value ?: 0f) * 2f * Math.PI.toFloat()
        val dx = cos(angle) * 32f
        val dy = sin(angle) * 32f
        translate((this.size.width - side) / 2f, (this.size.height - side) / 2f) {
            with(hand) { draw(Size(side, side)) }
            for (sign in -1..1 step 2) {
                translate((495f + sign * dx - 27f) * u, (642f + sign * dy - 27f) * u) {
                    with(eye) { draw(Size(54f * u, 54f * u)) }
                }
            }
        }
    }
}
