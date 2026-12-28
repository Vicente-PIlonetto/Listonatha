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

/** Quanto a sombra do Android se espalha para fora da forma: 3 desvios. Com menos, a luz sai cortada em quadrado. */
internal fun haloPad(blur: Int): Int = kotlin.math.ceil(3 * (0.57735f * blur + 0.5f)).toInt()

/** Lado da forma dentro da imagem: o que é pequeno fica no tamanho real; daí para cima, uma imagem só, esticada pelo meio. */
internal fun haloInner(length: Int, radius: Int, pad: Int): Int = length.coerceIn(1, 2 * (radius + pad) + 2)

/** Luz em volta da forma. O miolo fica vazio, para não sujar o que é transparente. */
fun Modifier.halo(radius: Dp, color: Color, blur: Dp): Modifier = if (color.alpha == 0f) this else drawWithCache {
    val b = blur.roundToPx()
    val r = radius.roundToPx()
    val pad = haloPad(b)
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    val patch = HaloCache.get(HaloCache.Key(haloInner(w, r, pad), haloInner(h, r, pad), r, b, color.toArgb()))
    val area = android.graphics.Rect(-pad, -pad, w + pad, h + pad)
    onDrawBehind { drawIntoCanvas { patch.draw(it.nativeCanvas, area) } }
}

/**
 * O desfoque é feito uma vez por formato e cor, numa imagem pequena que estica pelo meio (9-patch).
 * Refazer a sombra em cada cartão e a cada quadro travava a rolagem.
 */
private object HaloCache {
    data class Key(val w: Int, val h: Int, val r: Int, val blur: Int, val color: Int)
    private class Halo(val patch: android.graphics.NinePatch, val kb: Int)

    /** Até 8 MB de imagens. */
    private val made = object : android.util.LruCache<Key, Halo>(8 * 1024) {
        override fun sizeOf(key: Key, value: Halo) = value.kb
    }

    fun get(key: Key): android.graphics.NinePatch = (made.get(key) ?: make(key).also { made.put(key, it) }).patch

    private fun make(k: Key): Halo {
        val pad = haloPad(k.blur)
        val w = k.w + pad * 2
        val h = k.h + pad * 2
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val box = android.graphics.RectF(pad.toFloat(), pad.toFloat(), (w - pad).toFloat(), (h - pad).toFloat())
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.color = k.color or (0xFF shl 24)
        paint.setShadowLayer(k.blur.toFloat(), 0f, 0f, k.color)
        canvas.drawRoundRect(box, k.r.toFloat(), k.r.toFloat(), paint)
        paint.clearShadowLayer()
        paint.xfermode = android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)
        canvas.drawRoundRect(box, k.r.toFloat(), k.r.toFloat(), paint)
        return Halo(android.graphics.NinePatch(bmp, chunk(w / 2 - 1, h / 2 - 1), null), bmp.byteCount / 1024 + 1)
    }

    /** Formato Res_png_9patch: 2 px do meio esticam em cada direção, sem margem interna. */
    private fun chunk(x: Int, y: Int): ByteArray {
        val buf = java.nio.ByteBuffer.allocate(84).order(java.nio.ByteOrder.nativeOrder())
        buf.put(1).put(2).put(2).put(9)
        repeat(7) { buf.putInt(0) }
        buf.putInt(x).putInt(x + 2).putInt(y).putInt(y + 2)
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
