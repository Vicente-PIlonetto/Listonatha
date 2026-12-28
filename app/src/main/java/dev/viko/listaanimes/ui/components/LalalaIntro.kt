package dev.viko.listaanimes.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.domain.Lalala
import kotlin.math.PI
import kotlin.math.sin

/** A Mimi cantando na abertura: balança no "la" e pula no "pi". Tocar pula; com menos movimento, ela fica parada. */
@Composable
fun LalalaIntro(onDone: () -> Unit, sound: Boolean = true) {
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    var ms by remember { mutableFloatStateOf(0f) }
    val finish = remember { { IntroState.played = true; onDone() } }
    val track = remember { if (sound) lalalaTrack(ctx) else null }
    DisposableEffect(track) { onDispose { track?.let { runCatching { it.stop() }; it.release() } } }
    LaunchedEffect(Unit) {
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
                painterResource(if (pi) R.drawable.mimi_startled else R.drawable.mimi_sitting), null,
                modifier = Modifier.height(220.dp).graphicsLayer {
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
    val am = ctx.getSystemService(AudioManager::class.java)
    if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return null
    val rate = 22_050
    val pcm = Lalala.pcm(rate)
    AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
        .also { it.write(pcm, 0, pcm.size) }
}.getOrNull()
