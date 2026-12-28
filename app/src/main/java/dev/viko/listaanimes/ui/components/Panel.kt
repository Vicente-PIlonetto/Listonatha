package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlin.math.roundToInt

/** Canto no formato do tema: o Vytra usa cantos mais retos. */
@Composable
fun themeShape(radius: Dp = 8.dp): RoundedCornerShape = RoundedCornerShape(AppTheme.palette.corner(radius))

/** Luz em volta da forma. O miolo fica vazio, para não sujar o que é transparente. */
fun Modifier.halo(radius: Dp, color: Color, blur: Dp): Modifier = if (color.alpha == 0f) this else drawWithCache {
    val b = blur.roundToPx()
    val patch = HaloCache.get(radius.roundToPx(), b, color.toArgb())
    val area = android.graphics.Rect(-b, -b, size.width.roundToInt() + b, size.height.roundToInt() + b)
    onDrawBehind { drawIntoCanvas { patch.draw(it.nativeCanvas, area) } }
}

/**
 * O desfoque é feito uma vez por formato e cor, numa imagem pequena que estica pelo meio (9-patch).
 * Refazer a sombra em cada cartão e a cada quadro travava a rolagem.
 */
private object HaloCache {
    private val made = android.util.LruCache<Triple<Int, Int, Int>, android.graphics.NinePatch>(48)

    fun get(r: Int, b: Int, color: Int): android.graphics.NinePatch {
        val key = Triple(r, b, color)
        return made.get(key) ?: make(r, b, color).also { made.put(key, it) }
    }

    private fun make(r: Int, b: Int, color: Int): android.graphics.NinePatch {
        // Canto + sombra que entra pelo lado: depois disso a borda é igual e pode esticar.
        val fixed = b * 2 + r
        val side = fixed * 2 + 2
        val bmp = android.graphics.Bitmap.createBitmap(side, side, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val box = android.graphics.RectF(b.toFloat(), b.toFloat(), (side - b).toFloat(), (side - b).toFloat())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = color or (0xFF shl 24)
        paint.setShadowLayer(b.toFloat(), 0f, 0f, color)
        canvas.drawRoundRect(box, r.toFloat(), r.toFloat(), paint)
        paint.clearShadowLayer()
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        canvas.drawRoundRect(box, r.toFloat(), r.toFloat(), paint)
        return android.graphics.NinePatch(bmp, chunk(fixed, fixed + 2), null)
    }

    /** Formato Res_png_9patch: uma faixa que estica em cada direção, sem margem interna. */
    private fun chunk(from: Int, to: Int): ByteArray {
        val buf = java.nio.ByteBuffer.allocate(84).order(java.nio.ByteOrder.nativeOrder())
        buf.put(1).put(2).put(2).put(9)
        repeat(7) { buf.putInt(0) }
        buf.putInt(from).putInt(to).putInt(from).putInt(to)
        repeat(9) { buf.putInt(1) }
        return buf.array()
    }
}

/** Cartão ou etiqueta na cor de superfície do tema. No Vytra: borda fina e, nos maiores, luz em volta. */
@Composable
fun Modifier.panel(radius: Dp = 8.dp, color: Color = AppTheme.palette.surfaceAlt): Modifier {
    val p = AppTheme.palette
    // Minimalista: o cartão some e fica só o conteúdo. Etiquetas pequenas e cores de escolha continuam.
    if (p.flat && radius >= 8.dp && color == p.surfaceAlt) return clip(RoundedCornerShape(radius))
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
