package dev.viko.listaanimes.ui.components

import android.graphics.Bitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Desfoque feito uma vez, ao carregar a imagem (fica no cache do Coil junto com ela).
 * Substitui o Modifier.blur, que a GPU refaz a cada quadro e travava a transição de abrir a obra.
 *
 * [factor] é a força: 4 = leve (banner), 24 = forte (capa no fundo, conteúdo adulto).
 * Antes era só "encolher e ampliar", o que deixava o banner em quadradinhos; agora a imagem é
 * reduzida pouco e passa por três médias em caixa (parecido com um desfoque gaussiano), e a
 * ampliação na tela fica a cargo do desenho com filtro, que sai liso.
 */
class SoftBlur(private val factor: Int) : Transformation() {
    override val cacheKey: String = "softBlur2-$factor"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val strong = factor >= 8
        val scale = if (strong) 6 else 2
        val w = (input.width / scale).coerceAtLeast(2)
        val h = (input.height / scale).coerceAtLeast(2)
        val src = if (input.config == Bitmap.Config.ARGB_8888) input else input.copy(Bitmap.Config.ARGB_8888, false)
        val small = Bitmap.createScaledBitmap(src, w, h, true).let { if (it.isMutable) it else it.copy(Bitmap.Config.ARGB_8888, true) }
        val radius = if (strong) (factor / 4).coerceIn(2, 8) else (factor / 2).coerceIn(1, 4)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        val tmp = IntArray(w * h)
        repeat(3) {
            boxPass(px, tmp, w, h, radius, horizontal = true)
            boxPass(tmp, px, w, h, radius, horizontal = false)
        }
        small.setPixels(px, 0, w, 0, 0, w, h)
        return small
    }
}

/** Média móvel numa direção, com as bordas repetidas (sem halo escuro nos cantos). */
internal fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
    val lines = if (horizontal) h else w
    val len = if (horizontal) w else h
    val div = 2 * r + 1
    for (line in 0 until lines) {
        fun at(i: Int): Int {
            val c = i.coerceIn(0, len - 1)
            return if (horizontal) src[line * w + c] else src[c * w + line]
        }
        var a = 0; var rr = 0; var g = 0; var b = 0
        for (i in -r..r) { val p = at(i); a += p ushr 24; rr += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF }
        for (i in 0 until len) {
            val out = ((a / div) shl 24) or ((rr / div) shl 16) or ((g / div) shl 8) or (b / div)
            if (horizontal) dst[line * w + i] = out else dst[i * w + line] = out
            val add = at(i + r + 1); val sub = at(i - r)
            a += (add ushr 24) - (sub ushr 24)
            rr += ((add shr 16) and 0xFF) - ((sub shr 16) and 0xFF)
            g += ((add shr 8) and 0xFF) - ((sub shr 8) and 0xFF)
            b += (add and 0xFF) - (sub and 0xFF)
        }
    }
}
