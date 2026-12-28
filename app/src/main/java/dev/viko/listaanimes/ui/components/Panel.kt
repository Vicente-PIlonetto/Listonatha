package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.ui.theme.AppTheme

/** Canto no formato do tema: o Vytra usa cantos mais retos. */
@Composable
fun themeShape(radius: Dp = 8.dp): RoundedCornerShape = RoundedCornerShape(AppTheme.palette.corner(radius))

/** Luz em volta da forma. O miolo é recortado, para não sujar o que é transparente. */
fun Modifier.halo(radius: Dp, color: Color, blur: Dp): Modifier = if (color.alpha == 0f) this else drawWithCache {
    val r = radius.toPx()
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.copy(alpha = 1f).toArgb()
        setShadowLayer(blur.toPx(), 0f, 0f, color.toArgb())
    }
    val hole = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
    onDrawBehind {
        clipPath(hole, ClipOp.Difference) {
            // Meio pixel para dentro: a borda pintada não vaza pelo recorte.
            drawIntoCanvas { it.nativeCanvas.drawRoundRect(0.5f, 0.5f, size.width - 0.5f, size.height - 0.5f, r, r, paint) }
        }
    }
}

/** Cartão ou etiqueta na cor de superfície do tema. No Vytra: borda fina e, nos maiores, luz em volta. */
@Composable
fun Modifier.panel(radius: Dp = 8.dp, color: Color = AppTheme.palette.surfaceAlt): Modifier {
    val p = AppTheme.palette
    val edge = p.edge ?: return clip(RoundedCornerShape(radius)).background(color)
    val corner = p.corner(radius)
    val shape = RoundedCornerShape(corner)
    val lit = if (radius >= 8.dp) p.accent.copy(alpha = p.glow * 0.45f) else Color.Transparent
    return halo(corner, lit, 10.dp).clip(shape).background(color).border(1.dp, edge, shape)
}

/** Luz dos botões preenchidos e do que está escolhido; nada fora do Vytra. */
@Composable
fun Modifier.glow(color: Color = AppTheme.palette.accent, radius: Dp = 8.dp, on: Boolean = true): Modifier {
    val p = AppTheme.palette
    return if (!on || p.glow == 0f) this else halo(p.corner(radius), color.copy(alpha = p.glow), 14.dp)
}

/** [glow] para o Button do Material: a altura mínima iguala a área de toque à forma, e a luz sai encostada nela. */
@Composable
fun Modifier.buttonGlow(on: Boolean = true): Modifier =
    if (!on || AppTheme.palette.glow == 0f) this else heightIn(min = 48.dp).glow()
