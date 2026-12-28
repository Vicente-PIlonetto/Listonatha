package dev.viko.listaanimes.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.viewinterop.AndroidView
import dev.viko.listaanimes.R
import dev.viko.listaanimes.domain.Lalala
import dev.viko.listaanimes.i18n.t
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** A Mimi dança com o vídeo do meme. Sem som, sem internet ou se o vídeo falhar, ela canta a melodia do app ([LalalaSong]). */
@Composable
fun LalalaIntro(onDone: () -> Unit, sound: Boolean = true) {
    val ctx = LocalContext.current
    var video by remember { mutableStateOf(sound && audible(ctx) && online(ctx)) }
    if (video) LalalaVideo(onDone = { IntroState.played = true; onDone() }, onFail = { video = false }) else LalalaSong(onDone, sound)
}

@Composable
private fun LalalaVideo(onDone: () -> Unit, onFail: () -> Unit) {
    val ctx = LocalContext.current
    val still = remember { reducedMotion(ctx) }
    var playing by remember { mutableStateOf(false) }
    var ms by remember { mutableFloatStateOf(0f) }
    val done by rememberUpdatedState(onDone)
    val fail by rememberUpdatedState(onFail)
    LaunchedEffect(playing) {
        if (!playing) { delay(Lalala.VIDEO_WAIT_MS); fail() } else { delay(Lalala.VIDEO_MAX_MS); done() }
    }
    LaunchedEffect(playing) {
        if (!playing || still) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) withFrameNanos { ms = (it - start) / 1_000_000f }
    }
    val beat = (ms / BEAT_MS).toInt()
    val bump = sin((ms % BEAT_MS) / BEAT_MS * PI).toFloat()
    val hop = beat % 8 >= 4
    Column(
        Modifier.fillMaxSize().background(if (hop) Color(0xFFFFD84D) else Color(0xFFFF9EC4))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = { done() })
            .safeDrawingPadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painterResource(if (hop) R.drawable.mimi_startled else R.drawable.mimi_sitting), null,
            modifier = Modifier.height(170.dp).graphicsLayer {
                if (hop) translationY = -bump * 24.dp.toPx() else { val side = if (beat % 2 == 0) -1f else 1f; rotationZ = side * bump * 12f; translationX = side * bump * 14.dp.toPx() }
            },
        )
        AndroidView(
            factory = { c -> lalalaPlayer(c, { playing = true }, { done() }, { fail() }) },
            onRelease = { it.destroy() },
            modifier = Modifier.padding(top = 20.dp).weight(1f, fill = false).height(400.dp).width(225.dp),
        )
        Text(t("Pular"), style = MaterialTheme.typography.labelLarge, color = Color(0xFF3A1626), modifier = Modifier.padding(16.dp))
    }
}

private const val BEAT_MS = 230f

/** Player oficial do YouTube. Links do vídeo abrem fora do app; a página não navega aqui dentro. */
@android.annotation.SuppressLint("SetJavaScriptEnabled")
private fun lalalaPlayer(ctx: Context, onPlaying: () -> Unit, onEnded: () -> Unit, onFailed: () -> Unit): WebView = WebView(ctx).apply {
    setBackgroundColor(android.graphics.Color.BLACK)
    settings.javaScriptEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (request.hasGesture()) runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, request.url).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return request.isForMainFrame
        }
        /** Sem isto, a queda do processo do WebView derrubaria o app. */
        override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean { onFailed(); return true }
    }
    webChromeClient = android.webkit.WebChromeClient()
    addJavascriptInterface(object {
        @JavascriptInterface fun playing() { post { onPlaying() } }
        @JavascriptInterface fun ended() { post { onEnded() } }
        @JavascriptInterface fun failed() { post { onFailed() } }
    }, "Lalala")
    // O YouTube exige que o app se identifique pelo endereço da página.
    val origin = "https://${ctx.packageName}"
    loadDataWithBaseURL(origin, Lalala.page(origin), "text/html", "utf-8", null)
}

private fun audible(ctx: Context) = ctx.getSystemService(AudioManager::class.java).ringerMode == AudioManager.RINGER_MODE_NORMAL
private fun online(ctx: Context) = ctx.getSystemService(android.net.ConnectivityManager::class.java)
    .let { it.getNetworkCapabilities(it.activeNetwork) }?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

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
    if (!audible(ctx)) return null
    val rate = 22_050
    val pcm = Lalala.pcm(rate)
    AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
        .also { it.write(pcm, 0, pcm.size) }
}.getOrNull()
