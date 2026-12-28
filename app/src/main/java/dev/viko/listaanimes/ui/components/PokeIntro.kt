package dev.viko.listaanimes.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.i18n.t
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Abertura personalizada do #1 apoiador (#115): a Poke, gata branca em pixel art, se espreguiça e
 * termina levantando o troféu, com confete e o fundo azul × rosa. Os sprites ficam em assets/secret/poke (fora do git).
 * Sem os arquivos (build do CI), [pokeIntroAvailable] é falso e a abertura normal é usada.
 */
private val FRAMES = listOf(
    "04_deitada_sonolenta", "05_espreguicando", "06_espreguicando_bocejo",
    "05_espreguicando", "07_sentada_sorrindo", "08_sentada_trofeu",
)

/** Quanto tempo (ms) cada quadro de [FRAMES] fica na tela. */
private val HOLD = listOf(650L, 380L, 620L, 300L, 420L, 1300L)

/** Pixelify Sans (OFL, assets/licenses): letras em pixel, no mesmo estilo dos sprites. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val PixelFont = androidx.compose.ui.text.font.FontFamily(
    androidx.compose.ui.text.font.Font(
        dev.viko.listaanimes.R.font.pixelify_sans, FontWeight.Bold,
        variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(700)),
    ),
)

private val BLUE = Color(0xFF2E6BFF)
private val PINK = Color(0xFFFF4FA3)
private val PURPLE = Color(0xFF7B3FE4)
private val CONFETTI = listOf(PURPLE, PINK, BLUE, Color.White, Color(0xFFFFD84A), Color(0xFF9EF0FF))

fun pokeIntroAvailable(context: android.content.Context): Boolean =
    runCatching { context.assets.list("secret/poke")?.any { it.startsWith("08_") } == true }.getOrDefault(false)

private fun ease(x: Float): Float { val c = x.coerceIn(0f, 1f); return 1f - (1f - c) * (1f - c) * (1f - c) }

/** Momentos (ms) da abertura, contados pelo relógio dela: pausar congela tudo junto. */
private const val T_ENTER = 0f
private const val T_FRAMES = 120f
private val T_TROPHY = T_FRAMES + HOLD.dropLast(1).sum()
private val T_END = T_FRAMES + HOLD.sum()
private const val EXIT_MS = 300f

/**
 * [controls]: tela de teste; mostra pausar/continuar e recomeçar, tocar não pula e no fim ela fica parada no troféu.
 */
@Composable
fun PokeIntro(onDone: () -> Unit, controls: Boolean = false) {
    val ctx = LocalContext.current
    val noMotion = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val sprites: Map<String, ImageBitmap> = remember { PokeSprites.load(ctx) }
    val silhouette = ImageBitmap.imageResource(dev.viko.listaanimes.R.drawable.loader_cat_open)
    // Relógio da abertura em ms. Um só valor dirige tudo: fica fluido e dá para pausar.
    var clock by remember { androidx.compose.runtime.mutableFloatStateOf(if (noMotion) T_TROPHY + 900f else 0f) }
    var paused by remember { androidx.compose.runtime.mutableStateOf(false) }
    var runId by remember { mutableIntStateOf(0) }
    val finish = remember { { IntroState.played = true; onDone() } }

    LaunchedEffect(runId) {
        if (noMotion && !controls) { delay(900); finish(); return@LaunchedEffect }
        // Espera dois quadros desenhados e um respiro: no começo o app ainda está abrindo e a animação engasgaria.
        androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }
        if (!controls) Warmup.settle()
        var last = androidx.compose.runtime.withFrameNanos { it }
        var held = 0f
        while (true) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            // As abas são montadas por baixo enquanto ela anima: um quadro demorado conta no máximo
            // 34 ms, então a animação só atrasa um pouco em vez de pular.
            val warming = !controls && Warmup.active && !Warmup.done.value
            var step = ((now - last) / 1_000_000f).coerceAtMost(34f)
            // Ainda aquecendo no fim: segura no troféu até 300 ms antes de sair.
            if (warming && clock >= T_END && held < 300f) { held += step; step = 0f }
            if (!paused) clock += step
            last = now
            if (clock >= T_END + EXIT_MS) { if (controls) clock = T_END else { finish(); break } }
        }
    }

    // Só a pose muda a composição (6 vezes); o resto lê o relógio no desenho, sem recompor a cada quadro.
    val frame by remember { androidx.compose.runtime.derivedStateOf { frameAt(clock) } }
    val prev = (frame - 1).coerceAtLeast(0)
    val painters = remember(sprites) {
        sprites.mapValues { (_, bmp) -> BitmapPainter(bmp, IntOffset.Zero, IntSize(bmp.width, bmp.height), filterQuality = FilterQuality.None) }
    }

    // Confete em "pixels": quadradinhos com posição, cor e velocidade sorteadas uma vez.
    val pieces = remember {
        val r = Random(115)
        List(70) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 6.28f, r.nextInt(CONFETTI.size).toFloat()) }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    // O fundo de silhuetas vira um padrão pronto (2 × 2 células), desenhado uma vez; animar é só deslizá-lo.
    val pattern = remember(silhouette, density) { silhouettePattern(silhouette, with(density) { 72.dp.toPx() }, with(density) { 32.dp.toPx() }) }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exitAt(clock, controls) }
            .background(PURPLE)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (controls) paused = !paused else finish() },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = clock
            val w = size.width; val h = size.height
            val cell = pattern.width / 2f
            val shift = (c / 40f).dp.toPx() % (cell * 2)
            val brush = androidx.compose.ui.graphics.ShaderBrush(
                androidx.compose.ui.graphics.ImageShader(pattern, androidx.compose.ui.graphics.TileMode.Repeated, androidx.compose.ui.graphics.TileMode.Repeated),
            )
            drawContext.transform.translate(shift - cell * 2, shift - cell * 2)
            drawRect(brush, Offset.Zero, Size(w + cell * 4, h + cell * 4), alpha = 0.55f * enterAt(c))
            drawContext.transform.translate(cell * 2 - shift, cell * 2 - shift)
            val confetti = ((c - T_TROPHY) / 1900f).coerceIn(0f, 1f)
            if (confetti > 0f) {
                val px = 6.dp.toPx()
                pieces.forEach { (x0, y0, v, ph, ci) ->
                    val cy = (y0 - 0.55f + confetti * v * 1.4f) * h
                    val dx = kotlin.math.sin(ph + confetti * 9f) * 14.dp.toPx()
                    drawRect(CONFETTI[ci.toInt()].copy(alpha = (1.2f - confetti).coerceIn(0f, 1f)), Offset(x0 * w + dx, cy), Size(px, px))
                }
            }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            // Quadro anterior saindo e o novo entrando (140 ms), com a mesma respiração nos dois.
            Box(Modifier.size(256.dp).graphicsLayer {
                val e = enterAt(clock)
                val breath = (1f - kotlin.math.cos(clock / 900f * PI_F)) / 2f
                alpha = e
                translationY = (1f - e) * 40.dp.toPx()
                scaleY = 1f + 0.018f * breath; scaleX = 1f - 0.008f * breath
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.97f)
            }) {
                listOf(prev to true, frame to false).forEach { (i, leaving) ->
                    // Pixel art nítida: sem suavização ao ampliar 64 → 256 dp.
                    Image(
                        painters.getValue(FRAMES[i]), null,
                        modifier = Modifier.fillMaxSize().graphicsLayer { val b = blendAt(clock, frame); alpha = if (leaving) 1f - b else b },
                    )
                }
            }
            Text(
                t("Cuidado com os arranhões!"),
                style = TextStyle(
                    fontFamily = PixelFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = Color.White,
                    textAlign = TextAlign.Center, shadow = Shadow(Color(0xFF3A1680), Offset(0f, 6f), 0f),
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).graphicsLayer {
                    val phrase = ease((clock - T_TROPHY) / 420f)
                    alpha = phrase
                    scaleX = 0.85f + 0.15f * phrase; scaleY = scaleX
                },
            )
        }
        if (controls) androidx.compose.foundation.layout.Row(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            androidx.compose.material3.FilledTonalButton(onClick = { paused = !paused }) { Text(if (paused) t("Continuar") else t("Pausar")) }
            androidx.compose.material3.FilledTonalButton(onClick = { clock = 0f; paused = false; runId++ }) { Text(t("Recomeçar")) }
            androidx.compose.material3.FilledTonalButton(onClick = onDone) { Text(t("Fechar")) }
        }
        if (controls) Text(
            "${clock.toInt()} ms · ${FRAMES[frame]}", // tela de teste: recompor aqui não importa style = dev.viko.listaanimes.ui.theme.Mono.style(12), color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
        )
    }
}

private const val PI_F = 3.1415927f

private fun frameAt(clock: Float): Int {
    var acc = T_FRAMES; var frame = 0
    for (i in HOLD.indices) { if (clock >= acc) frame = i; acc += HOLD[i] }
    return frame
}

private fun blendAt(clock: Float, frame: Int): Float {
    if (frame == 0) return 1f
    val frameStart = T_FRAMES + HOLD.take(frame).sum()
    return ((clock - frameStart) / 140f).coerceIn(0f, 1f)
}

private fun enterAt(clock: Float) = ease((clock - T_ENTER) / 380f)

private fun exitAt(clock: Float, controls: Boolean) = if (controls) 0f else ((clock - T_END) / EXIT_MS).coerceIn(0f, 1f)

/**
 * Duas linhas de silhuetas (a de baixo deslocada meia célula), já pintadas no lilás:
 * repetida como textura, cobre a tela inteira com um só desenho.
 */
internal fun silhouettePattern(src: ImageBitmap, cell: Float, icon: Float, tint: Color = Color(0xFF9B6BF0)): ImageBitmap {
    val side = (cell * 2).toInt().coerceAtLeast(2)
    val out = ImageBitmap(side, side)
    val canvas = androidx.compose.ui.graphics.Canvas(out)
    val paint = androidx.compose.ui.graphics.Paint().apply {
        colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint)
        filterQuality = FilterQuality.None
    }
    val i = icon.toInt(); val c = cell.toInt()
    // Linha de cima em 0 e c; a de baixo em c/2 e c + c/2 (com a que passa da borda repetida do outro lado).
    listOf(0 to 0, c to 0, c / 2 to c, c + c / 2 to c, c / 2 - side to c).forEach { (x, y) ->
        canvas.drawImageRect(src, IntOffset.Zero, IntSize(src.width, src.height), IntOffset(x, y), IntSize(i, i), paint)
    }
    return out
}

/** Sprites da Poke, decodificados uma vez (a Activity já começa isso em segundo plano ao abrir). */
object PokeSprites {
    @Volatile private var cache: Map<String, ImageBitmap>? = null

    fun load(ctx: android.content.Context): Map<String, ImageBitmap> = cache ?: synchronized(this) {
        cache ?: FRAMES.distinct().associateWith { n ->
            ctx.assets.open("secret/poke/$n.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }.also { cache = it }
    }
}
