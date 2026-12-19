package dev.viko.listaanimes.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.delay

/**
 * Carregando: a cabeça de gata em pixel art piscando (silhueta na cor de destaque).
 * O ritmo acompanha a espera: pisca devagar no começo e mais rápido se demorar (impaciente).
 * O #1 apoiador pode trocar pela Poke colorida (sprites em assets/secret/poke, só em builds locais).
 */
@Composable
/** [poke]: força a Poke colorida (prévia do tema); null segue a configuração. */
fun CatLoader(modifier: Modifier = Modifier, size: Dp = 32.dp, tint: Color = AppTheme.palette.accent, blink: Boolean = true, poke: Boolean? = null) {
    val ctx = LocalContext.current
    // Pernida (Bleach), se escolhida: mesmo lugar, um pouco maior (a mão precisa de espaço; mínimo 48 dp).
    // Parada quando não está carregando (puxar para atualizar) ou com animações reduzidas.
    if (poke == null && LocalSettings.current.loaderPernida) {
        val still = !blink || remember { reducedMotion(ctx) }
        PernidaLoader(modifier, size = (size * 1.4f).coerceIn(48.dp, 96.dp), animate = !still)
        return
    }
    val usePoke = poke ?: LocalSettings.current.loaderPoke
    val colored: Pair<ImageBitmap, ImageBitmap>? = remember(usePoke) {
        if (!usePoke) null else runCatching {
            fun load(n: String) = ctx.assets.open("secret/poke/$n.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
            load("10_icone_32x32_frente") to load("11_icone_32x32_piscando")
        }.getOrNull()
    }
    val open = ImageBitmap.imageResource(R.drawable.loader_cat_open)
    val closed = ImageBitmap.imageResource(R.drawable.loader_cat_closed)
    var shut by remember { mutableStateOf(false) }
    LaunchedEffect(blink) {
        if (!blink) return@LaunchedEffect
        val start = System.currentTimeMillis()
        while (true) {
            val waited = System.currentTimeMillis() - start
            delay(when { waited < 2500 -> 1100L; waited < 6000 -> 650L; else -> 380L })
            shut = true; delay(130); shut = false
        }
    }
    val bmp = colored?.let { if (shut) it.second else it.first } ?: if (shut) closed else open
    Image(
        // Pixel art nítida: sem suavização ao ampliar.
        BitmapPainter(bmp, IntOffset.Zero, IntSize(bmp.width, bmp.height), filterQuality = FilterQuality.None), null,
        modifier = modifier.size(size),
        colorFilter = if (colored == null) ColorFilter.tint(tint) else null,
    )
}
