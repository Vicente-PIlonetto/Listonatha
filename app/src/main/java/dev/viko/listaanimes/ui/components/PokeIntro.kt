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
 * mostra o troféu, com confete e o fundo azul × rosa. Os sprites ficam em assets/secret/poke (fora do git).
 * Sem os arquivos (build do CI), [pokeIntroAvailable] é falso e a abertura normal é usada.
 */
private val FRAMES = listOf(
    "04_deitada_sonolenta", "05_espreguicando", "06_espreguicando_bocejo",
    "05_espreguicando", "07_sentada_sorrindo", "08_sentada_trofeu", "09_sentada_pata_piscando", "08_sentada_trofeu",
)

/** Quanto tempo (ms) cada quadro de [FRAMES] fica na tela. */
private val HOLD = listOf(650L, 380L, 620L, 300L, 420L, 600L, 260L, 500L)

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

@Composable
fun PokeIntro(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val noMotion = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val sprites: Map<String, ImageBitmap> = remember {
        FRAMES.distinct().associateWith { n ->
            ctx.assets.open("secret/poke/$n.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
        }
    }
    var frame by remember { mutableIntStateOf(0) }
    var prev by remember { mutableIntStateOf(0) }
    val blend = remember { Animatable(1f) }
    // Respiração contínua: leve, só para a pixel art não ficar parada entre um quadro e outro.
    val breath by androidx.compose.animation.core.rememberInfiniteTransition(label = "poke").animateFloat(
        0f, 1f, androidx.compose.animation.core.infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), androidx.compose.animation.core.RepeatMode.Reverse), label = "breath",
    )
    val slide = remember { Animatable(0f) }
    val enter = remember { Animatable(0f) }
    val confetti = remember { Animatable(0f) }
    val phrase = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val finish = remember { { IntroState.played = true; onDone() } }

    LaunchedEffect(Unit) {
        if (noMotion) {
            slide.snapTo(1f); enter.snapTo(1f); phrase.snapTo(1f); frame = 5
            delay(900); finish(); return@LaunchedEffect
        }
        // Espera dois quadros desenhados e um respiro: no começo o app ainda está abrindo e a animação engasgaria.
        androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }
        delay(250)
        coroutineScope {
            launch { slide.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
            launch { delay(180); enter.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch {
                delay(300)
                for (i in FRAMES.indices) {
                    if (i > 0) { prev = frame; blend.snapTo(0f); launch { blend.animateTo(1f, tween(140, easing = LinearEasing)) } }
                    frame = i
                    if (FRAMES[i].startsWith("08_") && confetti.value == 0f) {
                        launch { confetti.animateTo(1f, tween(1900, easing = LinearEasing)) }
                        launch { phrase.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
                    }
                    delay(HOLD[i])
                }
            }
        }
        exit.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
        finish()
    }

    // Confete em "pixels": quadradinhos com posição, cor e velocidade sorteadas uma vez.
    val pieces = remember {
        val r = Random(115)
        List(70) { floatArrayOf(r.nextFloat(), r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.8f, r.nextFloat() * 6.28f, r.nextInt(CONFETTI.size).toFloat()) }
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(Color(0xFF14082E))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        // Fundo: rosa em cima à esquerda, azul embaixo à direita, uma faixa roxa na diagonal entrando de lado.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val s = slide.value
            drawRect(PINK)
            val blue = Path().apply {
                moveTo(w * (1.6f - s), 0f); lineTo(w * 2f, 0f); lineTo(w * 2f, h); lineTo(w * (1.4f - s), h); close()
            }
            drawPath(blue, BLUE)
            val band = Path().apply {
                moveTo(w * (1.6f - s) - w * 0.10f, 0f); lineTo(w * (1.6f - s), 0f)
                lineTo(w * (1.4f - s), h); lineTo(w * (1.4f - s) - w * 0.10f, h); close()
            }
            drawPath(band, PURPLE)
            val c = confetti.value
            if (c > 0f) {
                val px = 6.dp.toPx()
                pieces.forEach { (x, y0, v, ph, ci) ->
                    val y = (y0 - 0.55f + c * v * 1.4f) * h
                    val dx = kotlin.math.sin(ph + c * 9f) * 14.dp.toPx()
                    drawRect(CONFETTI[ci.toInt()].copy(alpha = (1.2f - c).coerceIn(0f, 1f)), Offset(x * w + dx, y), Size(px, px))
                }
            }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            // Quadro anterior saindo e o novo entrando (140 ms), com a mesma respiração nos dois.
            Box(Modifier.size(256.dp).graphicsLayer {
                alpha = enter.value
                translationY = (1f - enter.value) * 40.dp.toPx()
                val b = breath
                scaleY = 1f + 0.018f * b; scaleX = 1f - 0.008f * b
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.97f)
            }) {
                listOf(prev to { 1f - blend.value }, frame to { blend.value }).forEach { (i, a) ->
                    val bmp = sprites.getValue(FRAMES[i])
                    // Pixel art nítida: sem suavização ao ampliar 64 → 256 dp.
                    Image(
                        BitmapPainter(bmp, IntOffset.Zero, IntSize(bmp.width, bmp.height), filterQuality = FilterQuality.None), null,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = a() },
                    )
                }
            }
            Text(
                t("Cuidado com os arranhões!"),
                style = TextStyle(
                    fontFamily = PixelFont, fontWeight = FontWeight.Bold, fontSize = 30.sp, color = Color.White,
                    textAlign = TextAlign.Center, shadow = Shadow(PURPLE, Offset(0f, 6f), 0f),
                ),
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp).graphicsLayer {
                    alpha = phrase.value
                    scaleX = 0.85f + 0.15f * phrase.value; scaleY = scaleX
                },
            )
        }
    }
}
