package dev.viko.listaanimes.ui.components

import android.graphics.Bitmap
import coil3.size.Size
import coil3.transform.Transformation

/**
 * Desfoque feito uma vez, ao carregar a imagem: reduz [factor] vezes e amplia de volta com suavização.
 * Substitui o Modifier.blur, que a GPU refaz a cada quadro (no cabeçalho do detalhe isso travava a
 * transição de abrir a obra). O resultado vai para o cache do Coil junto com a imagem.
 */
class SoftBlur(private val factor: Int) : Transformation() {
    override val cacheKey: String = "softBlur-$factor"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val w = (input.width / factor).coerceAtLeast(2)
        val h = (input.height / factor).coerceAtLeast(2)
        val small = Bitmap.createScaledBitmap(input, w, h, true)
        // Ampliar em dois passos deixa o borrado mais liso que um passo só.
        val mid = Bitmap.createScaledBitmap(small, w * 3, h * 3, true)
        return Bitmap.createScaledBitmap(mid, (w * 6).coerceAtMost(input.width), (h * 6).coerceAtMost(input.height), true)
    }
}
