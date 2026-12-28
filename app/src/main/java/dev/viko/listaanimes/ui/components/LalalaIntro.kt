package dev.viko.listaanimes.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.domain.Lalala
import dev.viko.listaanimes.i18n.t
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/** A Mimi dança a música do meme. Com o som desligado, ou nos builds sem o arquivo, fica a versão curta ([LalalaSong]). */
@Composable
fun LalalaIntro(onDone: () -> Unit, sound: Boolean = true) {
    val ctx = LocalContext.current
    val music = remember { if (sound && audible(ctx)) lalalaMusic(ctx) else null }
    if (music != null) LalalaDance(music, onDone) else LalalaSong(onDone, sound)
}

private val BG_LA = Color(0xFFFF9EC4)
private val BG_PI = Color(0xFFFFD84D)
private val BG_END = Color(0xFF8FD3FF)
private val INK = Color(0xFF3A1626)

@Composable
private fun LalalaDance(music: MediaPlayer, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    var ms by remember { mutableFloatStateOf(0f) }
    val finish = remember { { IntroState.played = true; onDone() } }
    val length = remember { music.duration }
    // Todas prontas antes de começar, para a troca de pose não engasgar.
    val la = listOf(painterResource(R.drawable.mimi_la_left), painterResource(R.drawable.mimi_la_right))
    val pi = listOf(painterResource(R.drawable.mimi_pi_down), painterResource(R.drawable.mimi_pi_up))
    val end = painterResource(R.drawable.mimi_finale)
    DisposableEffect(music) { onDispose { runCatching { music.stop() }; music.release() } }
    // Saiu do app no meio: a música não continua tocando sozinha.
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) { finish() }
    LaunchedEffect(Unit) {
        Warmup.settle()
        if (runCatching { music.start() }.isFailure) { finish(); return@LaunchedEffect }
        var last = withFrameNanos { it }
        // O relógio da tela dá a suavidade; a posição da música corrige o atraso aos poucos.
        while (ms < length) withFrameNanos { now ->
            ms += (now - last) / 1_000_000f
            last = now
            val at = runCatching { music.currentPosition }.getOrDefault(0)
            if (at in 1 until length) ms += (at - ms) * 0.1f
        }
        finish()
    }
    val step by remember { derivedStateOf { Lalala.step(ms) } }
    val beat by remember { derivedStateOf { Lalala.syllable(ms) } }
    val ground by animateColorAsState(when (step.part) { Lalala.Part.LA -> BG_LA; Lalala.Part.PI -> BG_PI; Lalala.Part.END -> BG_END }, tween(180), label = "fundo")
    Column(
        Modifier.fillMaxSize().background(ground)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = finish)
            .safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Image(
            when (step.part) { Lalala.Part.LA -> la[if (still) 0 else step.pose]; Lalala.Part.PI -> pi[if (still) 1 else step.pose]; Lalala.Part.END -> end }, null,
            modifier = Modifier.weight(1f, fill = false).height(400.dp).graphicsLayer {
                if (still) return@graphicsLayer
                transformOrigin = TransformOrigin(0.5f, 1f)
                val x = ((ms - 140f) / Lalala.SYLLABLE_MS).let { it - floor(it) }
                val bump = sin(x * PI).toFloat()
                when (step.part) {
                    Lalala.Part.LA -> { scaleY = 1f - 0.03f * bump; rotationZ = (if (step.pose == 0) -1 else 1) * 3f }
                    Lalala.Part.PI -> if (step.pose == 1) translationY = -bump * 36.dp.toPx() else scaleY = 1f - 0.05f * bump
                    // Nota longa: treme de leve, segurando o fôlego.
                    Lalala.Part.END -> { scaleX = 1.06f; scaleY = 1.06f; rotationZ = sin(ms / 28f) * 0.9f }
                }
            },
        )
        Text(
            when (step.part) { Lalala.Part.LA -> "LA"; Lalala.Part.PI -> "PI"; Lalala.Part.END -> "" },
            style = TextStyle(fontFamily = Wordmark, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp, color = INK),
            modifier = Modifier.padding(top = 12.dp).graphicsLayer { if (!still) rotationZ = if (beat % 2 == 0) -4f else 4f },
        )
        Text(t("Pular"), style = MaterialTheme.typography.labelLarge, color = INK, modifier = Modifier.padding(16.dp))
    }
}

/** null quando o build não traz o arquivo (CI, clones) ou o celular não consegue tocar. */
private fun lalalaMusic(ctx: Context): MediaPlayer? {
    val player = MediaPlayer()
    return try {
        player.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        ctx.assets.openFd(Lalala.MUSIC).use { player.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
        player.prepare()
        player
    } catch (e: Exception) {
        player.release()
        null
    }
}

private fun audible(ctx: Context) = ctx.getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_NORMAL

/** Balança no "la" e pula no "pi". Tocar pula; com menos movimento, ela fica parada. */
@Composable
private fun LalalaSong(onDone: () -> Unit, sound: Boolean) {
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    var ms by remember { mutableFloatStateOf(0f) }
    val finish = remember { { IntroState.played = true; onDone() } }
    val track = remember { if (sound) lalalaTrack(ctx) else null }
    DisposableEffect(track) { onDispose { track?.let { runCatching { it.stop() }; it.release() } } }
    LaunchedEffect(Unit) {
        Warmup.settle()
        runCatching { track?.play() }
        val start = withFrameNanos { it }
        while (ms < Lalala.totalMs) withFrameNanos { ms = (it - start) / 1_000_000f }
        finish()
    }
    val i = Lalala.notes.indexOfLast { ms >= it.startMs }
    val note = Lalala.notes.getOrNull(i)
    val pi = note?.pi == true
    val x = note?.let { ((ms - it.startMs) / it.ms).coerceIn(0f, 1f) } ?: 1f
    val bump = if (still) 0f else sin(x * PI).toFloat()
    val side = if (i % 2 == 0) -1f else 1f
    Box(
        Modifier.fillMaxSize().background(if (pi) Color(0xFFFFD84D) else Color(0xFFFF9EC4))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = finish),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(if (pi) R.drawable.mimi_pi_up else if (i % 2 == 0) R.drawable.mimi_la_left else R.drawable.mimi_la_right), null,
                modifier = Modifier.height(300.dp).graphicsLayer {
                    if (pi) translationY = -bump * 34.dp.toPx() else { rotationZ = side * bump * 12f; translationX = side * bump * 14.dp.toPx() }
                },
            )
            Text(
                note?.word.orEmpty(),
                style = TextStyle(fontFamily = Wordmark, fontWeight = FontWeight.ExtraBold, fontSize = 72.sp, color = Color(0xFF3A1626)),
                modifier = Modifier.padding(top = 20.dp).graphicsLayer { val s = 1f + bump * 0.18f; scaleX = s; scaleY = s },
            )
        }
    }
}

/** Mesma regra da Shikai: só com a campainha no modo normal. Sem som, a animação segue igual. */
private fun lalalaTrack(ctx: android.content.Context): AudioTrack? = runCatching {
    if (!audible(ctx)) return null
    val rate = 22_050
    val pcm = Lalala.pcm(rate)
    AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
        .also { it.write(pcm, 0, pcm.size) }
}.getOrNull()
