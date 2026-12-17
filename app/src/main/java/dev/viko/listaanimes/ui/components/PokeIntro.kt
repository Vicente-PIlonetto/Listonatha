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
    val sprites: Map<String, ImageBitmap> = remember {
        FRAMES.distinct().associateWith { n ->
            ctx.assets.open("secret/poke/$n.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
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
        delay(200)
        var last = androidx.compose.runtime.withFrameNanos { it }
        while (true) {
            val now = androidx.compose.runtime.withFrameNanos { it }
            if (!paused) clock += (now - last) / 1_000_000f
            last = now
            if (clock >= T_END + EXIT_MS) { if (controls) clock = T_END else { finish(); break } }
        }
    }

    // Quadro atual pelo relógio.
    var acc = T_FRAMES; var frame = 0
    for (i in HOLD.indices) { if (clock >= acc) frame = i; acc += HOLD[i] }
    val frameStart = T_FRAMES + HOLD.take(frame).sum()
    val blend = if (frame == 0) 1f else ((clock - frameStart) / 140f).coerceIn(0f, 1f)
    val prev = (frame - 1).coerceAtLeast(0)
    val enter = ease((clock - T_ENTER) / 380f)
    val confetti = ((clock - T_TROPHY) / 1900f).coerceIn(0f, 1f)
    val phrase = ease((clock - T_TROPHY) / 420f)
    val exit = if (controls) 0f else ((clock - T_END) / EXIT_MS).coerceIn(0f, 1f)
    val breath = (1f - kotlin.math.cos(clock / 900f * PI_F)) / 2f

    // Confete em "pixels": quadradinhos com posição, cor e velocidade sorteadas uma vez.
    val pieces = remember {
        val r = Random(115)
        List(70) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 6.28f, r.nextInt(CONFETTI.size).toFloat()) }
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit }
            .background(PURPLE)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (controls) paused = !paused else finish() },
    ) {
        // Fundo roxo com a silhueta pixelada da Poke repetida, deslizando devagar na diagonal.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val cell = 72.dp.toPx(); val icon = 32.dp.toPx()
            val shift = (clock / 40f).dp.toPx() % cell
            val tint = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFF9B6BF0))
            var row = -1
            var y = -cell + shift
            while (y < h + cell) {
                var x = -cell + shift + (if (row % 2 == 0) cell / 2 else 0f)
                while (x < w + cell) {
                    drawImage(
                        silhouette, IntOffset.Zero, IntSize(silhouette.width, silhouette.height),
                        IntOffset(x.toInt(), y.toInt()), IntSize(icon.toInt(), icon.toInt()),
                        colorFilter = tint, filterQuality = FilterQuality.None, alpha = 0.55f * enter,
                    )
                    x += cell
                }
                y += cell; row++
            }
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
                alpha = enter
                translationY = (1f - enter) * 40.dp.toPx()
                scaleY = 1f + 0.018f * breath; scaleX = 1f - 0.008f * breath
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.97f)
            }) {
                listOf(prev to 1f - blend, frame to blend).forEach { (i, a) ->
                    val bmp = sprites.getValue(FRAMES[i])
                    // Pixel art nítida: sem suavização ao ampliar 64 → 256 dp.
                    Image(
                        BitmapPainter(bmp, IntOffset.Zero, IntSize(bmp.width, bmp.height), filterQuality = FilterQuality.None), null,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = a },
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
            "${clock.toInt()} ms · ${FRAMES[frame]}", style = dev.viko.listaanimes.ui.theme.Mono.style(12), color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 48.dp),
        )
    }
}

private const val PI_F = 3.1415927f
