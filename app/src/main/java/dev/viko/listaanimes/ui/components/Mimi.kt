package dev.viko.listaanimes.ui.components

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.domain.MimiRules
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MimiPose(val drawable: Int) {
    LYING(R.drawable.mimi_lying),
    PEEK_SIDE(R.drawable.mimi_peek_side),
    SITTING(R.drawable.mimi_sitting),
}

/**
 * A Mimi como easter egg: aparece em ~5% das vezes que a tela abre ([MimiRules]).
 * Tocou nela, ela se assusta, sai correndo para a borda mais próxima e não volta nesta tela até o app reabrir.
 */
@Composable
fun MimiEgg(pose: MimiPose, screenKey: String, modifier: Modifier = Modifier, height: Dp = 96.dp, always: Boolean = false) {
    val rules = MimiRules.session
    val enabled = LocalSettings.current.mimiEggs
    var visible by remember(screenKey, enabled) { mutableStateOf(always || rules.shouldAppear(screenKey, enabled)) }
    if (!visible) return
    val eggC = dev.viko.listaanimes.ui.nav.LocalContainer.current
    androidx.compose.runtime.LaunchedEffect(screenKey) { eggC.settings.foundEgg(dev.viko.listaanimes.domain.Egg.MIMI_SEEN) }
    var startled by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(false) }
    val jump = remember { Animatable(0f) }
    val run = remember { Animatable(0f) }
    var centerX by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenW = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val toRight = centerX > screenW / 2
    val drawable = when {
        running -> R.drawable.mimi_running
        startled -> R.drawable.mimi_startled
        else -> pose.drawable
    }
    // Tema da Poke: ela no lugar da Mimi (sprites em pixel art, sem suavizar).
    val pokeSprite = rememberPokeSprite(
        when { running -> "05_espreguicando"; startled -> "06_espreguicando_bocejo"; pose == MimiPose.LYING -> "04_deitada_sonolenta"; else -> "07_sentada_sorrindo" },
    )
    Image(
        pokeSprite ?: painterResource(drawable), null,
        modifier = modifier.height(height)
            .onGloballyPositioned { centerX = it.positionInWindow().x + it.size.width / 2f }
            .graphicsLayer {
                translationY = -jump.value * 12.dp.toPx()
                // Correndo: vai até sair da tela pelo lado mais perto.
                val distance = if (toRight) screenW - centerX + size.width else -(centerX + size.width)
                translationX = run.value * distance
                scaleX = if (running && !toRight) -1f else 1f
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, enabled = !startled) {
                startled = true
                scope.launch {
                    jump.animateTo(1f, tween(90)); jump.animateTo(0f, tween(60))
                    running = true
                    run.animateTo(1f, tween(450, easing = FastOutLinearInEasing))
                    rules.ranAway(screenKey)
                    eggC.settings.foundEgg(dev.viko.listaanimes.domain.Egg.MIMI_SCARED)
                    delay(50)
                    visible = false
                }
            },
    )
}

/** Tela de "não encontrado" (link quebrado, obra/pessoa removida do AniList): a Mimi espiando, sempre. */
@Composable
fun NotFoundState(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        MimiEgg(MimiPose.PEEK_SIDE, screenKey = "notfound", height = 140.dp, always = true)
        Text(
            text, style = MaterialTheme.typography.bodyLarge, color = AppTheme.palette.textSecondary,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 16.dp),
        )
    }
}


/** Sprite da Poke de assets/secret/poke quando o tema dela está ligado; null = usa a Mimi (ou build sem os sprites). */
@Composable
fun rememberPokeSprite(name: String): androidx.compose.ui.graphics.painter.Painter? {
    if (!LocalSettings.current.mascotPoke) return null
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val bmp = remember(name) {
        runCatching { ctx.assets.open("secret/poke/$name.png").use { android.graphics.BitmapFactory.decodeStream(it).asImageBitmap() } }.getOrNull()
    } ?: return null
    return remember(bmp) { androidx.compose.ui.graphics.painter.BitmapPainter(bmp, filterQuality = androidx.compose.ui.graphics.FilterQuality.None) }
}
