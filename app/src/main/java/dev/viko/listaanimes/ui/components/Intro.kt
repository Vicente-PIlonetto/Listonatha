package dev.viko.listaanimes.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** A animação de abertura só toca quando o app é carregado na memória. */
object IntroState {
    var played = false

    /** Nome da conta, lido antes da abertura só quando ainda não foi guardado. */
    var account: String? = null

    /** Sorteio da abertura rara, uma vez por carregamento. */
    private val roll = kotlin.random.Random.nextInt(dev.viko.listaanimes.domain.Lalala.ODDS)
    fun lalala(ctx: android.content.Context): Boolean {
        val ui = ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE)
        val saved = if (ui.contains("lalala")) ui.getBoolean("lalala", false) else null
        return dev.viko.listaanimes.domain.Lalala.plays(dev.viko.listaanimes.domain.Lalala.always(saved, account), roll)
    }
}

internal val Wordmark = FontFamily(Font(R.font.bricolage_grotesque_extrabold, FontWeight.ExtraBold))
private const val WORD = "Listonatha"

/** Estrelas fixas do tema escuro (x, y em fração da tela, raio em dp). */
private val STARS = listOf(
    Triple(0.12f, 0.14f, 1.6f), Triple(0.82f, 0.10f, 1.2f), Triple(0.68f, 0.24f, 1.8f), Triple(0.24f, 0.32f, 1.0f),
    Triple(0.90f, 0.38f, 1.4f), Triple(0.08f, 0.56f, 1.2f), Triple(0.38f, 0.70f, 1.0f), Triple(0.76f, 0.66f, 1.6f),
    Triple(0.18f, 0.84f, 1.4f), Triple(0.58f, 0.88f, 1.1f), Triple(0.92f, 0.82f, 1.0f), Triple(0.48f, 0.16f, 1.2f),
)

/**
 * Abertura. Apoiadores veem a animação completa ([SupporterIntro]); os demais, o contorno da Mimi piscando ([OutlineIntro]).
 * [supporter] null = ainda não se sabe (selos carregando): mostra só o fundo por até 300 ms e então decide, uma vez só.
 */
@Composable
fun IntroOverlay(supporter: Boolean?, onDone: () -> Unit, poke: Boolean = false, shikai: Boolean = false, sound: Boolean = true, lalala: Boolean = false) {
    if (lalala) { LalalaIntro(onDone, sound); return }
    // Shikai falhou (imagem faltando): segue com a abertura que estaria escolhida sem ela.
    var shikaiFailed by remember { mutableStateOf(false) }
    if (shikai && !shikaiFailed) { ShikaiIntro(onDone, onFail = { shikaiFailed = true }, sound = sound); return }
    if (poke) { PokeIntro(onDone); return }
    var waited by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(300); waited = true }
    var chosen by remember { mutableStateOf<Boolean?>(null) }
    if (chosen == null && (supporter != null || waited)) chosen = supporter == true
    when (chosen) {
        true -> SupporterIntro(onDone)
        false -> OutlineIntro(onDone)
        null -> Box(Modifier.fillMaxSize().background(introBackground()))
    }
}

@Composable
private fun introBackground(): Brush {
    val p = AppTheme.palette
    val dark = p.background.luminance() < 0.5f
    return when {
        dark && p.background == Color.Black -> Brush.radialGradient(listOf(Color(0xFF120B30), Color.Black))
        dark -> Brush.radialGradient(listOf(Color(0xFF2A1F6E), Color(0xFF0E0A26)))
        else -> Brush.radialGradient(listOf(Color(0xFFFFF7EC), Color(0xFFFFE0BD)))
    }
}

/** Contorno da cabeça da Mimi: aparece, pisca duas vezes e some. Tocar pula. */
@Composable
private fun OutlineIntro(onDone: () -> Unit) {
    val p = AppTheme.palette
    val dark = p.background.luminance() < 0.5f
    val ink = if (dark) Color(0xFFFFF4E6) else Color(0xFF5A2E0E)
    val ctx = LocalContext.current
    val noMotion = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
    val enter = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    var closed by remember { mutableStateOf(false) }
    val finish = remember { { IntroState.played = true; onDone() } }

    LaunchedEffect(Unit) {
        if (noMotion) { enter.snapTo(1f); name.snapTo(1f); delay(700); finish(); return@LaunchedEffect }
        Warmup.settle()
        enter.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        delay(260)
        repeat(2) { i ->
            closed = true; delay(110); closed = false
            if (i == 0) delay(170)
        }
        // Depois de piscar, o nome aparece embaixo.
        delay(120)
        name.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        delay(520)
        // As abas são montadas por baixo durante a animação; se ainda faltar, segura um pouco antes de sair.
        Warmup.await(300)
        exit.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        finish()
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(introBackground())
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(if (closed) R.drawable.mimi_head_outline_closed else R.drawable.mimi_icon_head_outline), null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink),
                modifier = Modifier.width(150.dp).graphicsLayer {
                    alpha = enter.value
                    val sc = 0.92f + 0.08f * enter.value
                    scaleX = sc; scaleY = sc
                },
            )
            Text(
                WORD,
                style = TextStyle(
                    fontFamily = Wordmark, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, color = ink,
                    shadow = if (dark) Shadow(Color(0xAA9C7CFF), blurRadius = 18f) else null,
                ),
                modifier = Modifier.padding(top = 14.dp).graphicsLayer {
                    alpha = name.value
                    translationY = (1f - name.value) * 12.dp.toPx()
                },
            )
        }
    }
}

/**
 * Abertura dos apoiadores: as letras de "Listonatha" entram uma a uma, a Mimi espia por trás do nome e pula para cima dele.
 * Claro = "Bala de leite"; escuro/OLED = "Noite estrelada". Tocar pula. Sem animações no sistema, mostra só o quadro final.
 */
@Composable
private fun SupporterIntro(onDone: () -> Unit) {
    val p = AppTheme.palette
    val dark = p.background.luminance() < 0.5f
    val oled = dark && p.background == Color.Black
    val ctx = LocalContext.current
    val noMotion = remember { android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }

    val letters = remember { List(WORD.length) { Animatable(0f) } }
    val peek = remember { Animatable(0f) }
    val hop = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val finish = remember { { IntroState.played = true; onDone() } }

    LaunchedEffect(Unit) {
        if (noMotion) {
            letters.forEach { it.snapTo(1f) }; peek.snapTo(1f); hop.snapTo(1f)
            delay(600); finish(); return@LaunchedEffect
        }
        Warmup.settle()
        coroutineScope {
            letters.forEachIndexed { i, a -> launch { delay(150L + i * 70L); a.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 380f)) } }
            launch { delay(1050); peek.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            launch { delay(1700); hop.animateTo(1f, tween(420, easing = LinearEasing)) }
        }
        delay(250)
        // As abas são montadas por baixo durante a animação; se ainda faltar, segura um pouco antes de sair.
        Warmup.await(300)
        exit.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        finish()
    }

    val bg = when {
        oled -> Brush.radialGradient(listOf(Color(0xFF120B30), Color.Black))
        dark -> Brush.radialGradient(listOf(Color(0xFF2A1F6E), Color(0xFF0E0A26)))
        else -> Brush.radialGradient(listOf(Color(0xFFFFF7EC), Color(0xFFFFE0BD)))
    }
    val ink = if (dark) Color(0xFFFFF4E6) else Color(0xFF5A2E0E)

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit.value }
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
    ) {
        if (dark) Canvas(Modifier.fillMaxSize()) {
            STARS.forEachIndexed { i, (x, y, r) ->
                val twinkle = 0.55f + 0.45f * letters[i % letters.size].value
                drawCircle(Color.White.copy(alpha = 0.7f * twinkle), r.dp.toPx(), Offset(x * size.width, y * size.height))
            }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            // Área da Mimi: o fundo dela é a linha de cima do nome; o que passa para baixo fica escondido "atrás" do nome.
            Box(Modifier.width(220.dp).height(150.dp).clipToBounds(), contentAlignment = Alignment.BottomCenter) {
                // Os valores animados são lidos só dentro de graphicsLayer: a cada quadro só redesenha, sem recompor.
                // Espiando: sobe por trás do nome e some quando pula.
                Image(
                    painterResource(R.drawable.mimi_peek), null,
                    modifier = Modifier.width(118.dp).graphicsLayer {
                        val h = hop.value
                        translationY = (1f - peek.value) * 120.dp.toPx() + h * 30.dp.toPx()
                        alpha = if (h < 0.35f) 1f else 0f
                    },
                )
                // Sentada em cima do nome, depois do pulo.
                Image(
                    painterResource(R.drawable.mimi_sitting), null,
                    modifier = Modifier.height(138.dp).graphicsLayer {
                        val h = hop.value
                        translationY = -sin(h * PI.toFloat()) * 34.dp.toPx() + (1f - h) * 40.dp.toPx()
                        alpha = if (h < 0.35f) 0f else 1f
                        val squash = if (h >= 1f) 1f else 1f + 0.06f * sin(h * PI.toFloat())
                        scaleY = squash; scaleX = 2f - squash
                        transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    },
                )
            }
            Row {
                WORD.forEachIndexed { i, ch ->
                    Text(
                        ch.toString(),
                        style = TextStyle(
                            fontFamily = Wordmark, fontWeight = FontWeight.ExtraBold, fontSize = 46.sp, color = ink,
                            shadow = if (dark) Shadow(Color(0xAA9C7CFF), blurRadius = 18f) else null,
                        ),
                        modifier = Modifier.graphicsLayer {
                            val v = letters[i].value
                            alpha = v.coerceIn(0f, 1f)
                            // Claro: as letras caem e assentam; escuro: sobem acendendo.
                            translationY = (1f - v) * (if (dark) 14.dp.toPx() else -22.dp.toPx())
                        },
                    )
                }
            }
        }
    }
}
