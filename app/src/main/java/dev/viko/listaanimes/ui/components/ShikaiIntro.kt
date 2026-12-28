package dev.viko.listaanimes.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import dev.viko.listaanimes.domain.ShikaiTimeline as T
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Imagens da abertura Shikai (assets/shikai, sem escala por densidade). Papel, logo e personagem ficam
 * durante a abertura; das seis folhas de energia, só a atual e a seguinte. Tudo é preparado fora da thread principal.
 */
object ShikaiAssets {
    class Base(val paper: ImageBitmap, val logoMask: ByteArray, val character: ImageBitmap)

    @Volatile var base: Base? = null
        private set
    /** Folhas 1–6 já com o recorte claro (alfa = maior componente RGB, pré-multiplicado). */
    private val sheets = arrayOfNulls<ImageBitmap>(T.FX_SHEETS + 1)
    /** Última linha da folha 6 (quadros 68–71) sem recorte: o impacto cobre a tela com o fundo preto dele. */
    @Volatile private var impact: ImageBitmap? = null
    private val lock = Mutex()

    private fun decode(ctx: Context, name: String, mutable: Boolean = false): Bitmap =
        ctx.assets.open("shikai/$name").use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply {
                inScaled = false
                inMutable = mutable
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }) ?: error("shikai/$name")
        }

    /** Papel, logo, personagem e as duas primeiras folhas. Lança se faltar algo (aí entra a abertura normal). */
    suspend fun preload(ctx: Context) = withContext(Dispatchers.Default) {
        lock.withLock {
            if (base == null) {
                val logo = decode(ctx, "logo.png")
                val px = IntArray(logo.width * logo.height)
                logo.getPixels(px, 0, logo.width, 0, 0, logo.width, logo.height)
                logo.recycle()
                base = Base(
                    decode(ctx, "papel_limpo.png").asImageBitmap(),
                    ByteArray(px.size) { (px[it] ushr 24).toByte() },
                    decode(ctx, "ichigo_alpha.png").asImageBitmap(),
                )
            }
        }
        ensure(ctx, 1); ensure(ctx, 2)
    }

    fun sheet(k: Int): ImageBitmap? = sheets.getOrNull(k)
    fun impactRow(): ImageBitmap? = impact

    /** Carrega a folha [k] (1–6) se ainda não está na memória. */
    suspend fun ensure(ctx: Context, k: Int) = withContext(Dispatchers.Default) {
        if (k !in 1..T.FX_SHEETS) return@withContext
        lock.withLock {
            if (sheets[k] != null) return@withLock
            val bmp = decode(ctx, "fx0$k.webp", mutable = true)
            if (k == T.FX_SHEETS) impact = Bitmap.createBitmap(bmp, 0, T.FX_CELL * 2, bmp.width, T.FX_CELL).asImageBitmap()
            lighten(bmp)
            sheets[k] = bmp.asImageBitmap()
        }
    }

    /** Solta as folhas que não são mais necessárias no quadro [n]. */
    fun trim(n: Int) {
        val keep = T.neededSheets(n)
        for (k in 1..T.FX_SHEETS) if (k !in keep && sheets[k] != null && k < T.sheet(n)) sheets[k] = null
    }

    /** Fim da abertura: nada fica na memória. */
    fun release() {
        base = null; impact = null
        sheets.fill(null)
    }

    /**
     * light() do editor: a energia vem em fundo preto; alfa = maior componente RGB e a cor é reconstruída.
     * setPixels recebe cor não pré-multiplicada (cor / alfa) e o Android pré-multiplica uma vez só.
     */
    private fun lighten(bmp: Bitmap) {
        bmp.setHasAlpha(true)
        val w = bmp.width
        val rows = 64
        val buf = IntArray(w * rows)
        var y = 0
        while (y < bmp.height) {
            val h = min(rows, bmp.height - y)
            bmp.getPixels(buf, 0, w, 0, y, w, h)
            for (i in 0 until w * h) {
                val c = buf[i]
                val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
                val a = max(r, max(g, b))
                buf[i] = if (a == 0) 0 else (a shl 24) or ((r * 255 / a) shl 16) or ((g * 255 / a) shl 8) or (b * 255 / a)
            }
            bmp.setPixels(buf, 0, w, 0, y, w, h)
            y += h
        }
    }
}

/**
 * Logo da Bleach animada como no background() do editor: as chamas dos lados ondulam por linha,
 * um reflexo azul passa junto com a energia e as bordas acendem no pulso. Um só bitmap, reaproveitado a cada quadro.
 */
private class ShikaiLogo(private val mask: ByteArray) {
    val bitmap: Bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
    val image: ImageBitmap = bitmap.asImageBitmap()
    private val px = IntArray(W * H)
    private val canvas = android.graphics.Canvas(bitmap)
    private val paint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP) }
    private val edge = LinearGradient(
        0f, 0f, W.toFloat(), 0f,
        intArrayOf(0xFF006CD5.toInt(), 0xFF006CD5.toInt(), 0x00006CD5, 0x00006CD5, 0xFF006CD5.toInt(), 0xFF006CD5.toInt()),
        floatArrayOf(0f, .116f, .185f, .815f, .884f, 1f), Shader.TileMode.CLAMP,
    )
    private var drawn = -1

    fun render(n: Int) {
        if (n == drawn) return
        drawn = n
        val t = n * Math.PI / 36
        val amp = T.MOTION
        for (y in 0 until H) {
            val f = ((140 - y) / 115.0).coerceIn(0.0, 1.0).pow(1.5) * amp
            val a = f * (4 * sin(t * 3 + y * .064) + 2 * sin(t * 5 - y * .04))
            val b = f * (4 * sin(t * 3 - y * .055 + 1) + 2 * sin(t * 4 + y * .04))
            val row = y * W
            for (x in 0 until W) {
                if (x < 2 || x >= W - 2) { px[row + x] = 0; continue }
                val shift = (if (x < 300) a else b) * ((abs(x - 300) - 214) / 35.0).coerceIn(0.0, 1.0)
                val u = x - shift
                val ix = floor(u).toInt().coerceIn(0, W - 2)
                val v = (u - ix).coerceIn(0.0, 1.0)
                val al = ((1 - v) * (mask[row + ix].toInt() and 0xFF) + v * (mask[row + ix + 1].toInt() and 0xFF)).toInt()
                px[row + x] = (al shl 24) or 0x232026
            }
        }
        bitmap.setPixels(px, 0, W, 0, 0, W, H)
        // Reflexo que atravessa a logo junto com a energia.
        val sx = (n - 10) * 22f - 100f
        paint.shader = LinearGradient(
            sx - 99, 0f, sx + 110, 69f,
            intArrayOf(0x00007BFF, 0x80007BFF.toInt(), 0xFF89ECFF.toInt(), 0xAA159CFF.toInt(), 0x00007BFF),
            floatArrayOf(0f, .35f, .5f, .62f, 1f), Shader.TileMode.CLAMP,
        )
        paint.alpha = (T.SHINE * 255).toInt()
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), paint)
        paint.shader = edge
        paint.alpha = (T.SHINE * T.pulse(n) * .85f * 255).toInt()
        canvas.drawRect(0f, 0f, W.toFloat(), H.toFloat(), paint)
        bitmap.prepareToDraw()
    }

    companion object { const val W = 600; const val H = 160 }
}

/** Animações desligadas no sistema (Remover animações / escala 0). */
internal fun reducedMotion(ctx: Context): Boolean = dev.viko.listaanimes.ui.theme.A11y.reduceMotion ||
    android.provider.Settings.Global.getFloat(ctx.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * Abertura Shikai: papel, logo, Ichigo e a energia, nessa ordem, até o impacto cobrir a tela de azul.
 * Pública e opcional (Personalizar → Abertura). [sound] = o som está ligado no app.
 * Se uma imagem faltar ou falhar, chama [onFail] (a abertura normal assume); tocar pula.
 */
@Composable
fun ShikaiIntro(onDone: () -> Unit, onFail: () -> Unit, sound: Boolean = true) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext
    val noMotion = remember { reducedMotion(ctx) }
    var ready by remember { mutableStateOf(ShikaiAssets.base != null && ShikaiAssets.sheet(1) != null) }
    var frame by remember { mutableIntStateOf(0) }
    var exit by remember { mutableFloatStateOf(0f) }
    var name by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val audio = remember { ShikaiAudio(app) }
    var finished by remember { mutableStateOf(false) }
    // Entrega o controle ao app uma vez só (fim, toque, saída do app ou falha).
    val finish: () -> Unit = remember {
        {
            if (!finished) {
                finished = true
                audio.release()
                IntroState.played = true
                onDone()
                ShikaiAssets.release()
            }
        }
    }
    val fail: () -> Unit = remember {
        { if (!finished) { finished = true; audio.release(); ShikaiAssets.release(); onFail() } }
    }

    // Sair do app no meio (ou girar a tela): para o som e libera a navegação; não toca de novo.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) finish() }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); audio.release() }
    }

    LaunchedEffect(Unit) {
        if (!ready) {
            val ok = runCatching { ShikaiAssets.preload(app) }.isSuccess
            if (!ok) { fail(); return@LaunchedEffect }
            ready = true
        }
        if (finished) return@LaunchedEffect
        // Conta como tocada já no começo: recriar a tela não repete a abertura nem o som.
        IntroState.played = true
        if (noMotion) { frame = 0; delay(700); finish(); return@LaunchedEffect }
        Warmup.settle()
        if (finished) return@LaunchedEffect
        if (sound) audio.start()
        val start = withFrameNanos { it }
        var held = 0L
        var lastSheet = 1
        while (!finished) {
            val now = withFrameNanos { it }
            val ms = (now - start) / 1_000_000
            val n = T.frameAt(ms)
            if (n != frame) frame = n
            val na = T.nameAlpha(ms)
            if (na != name) name = na
            val k = T.sheet(n)
            if (k != lastSheet) {
                lastSheet = k
                ShikaiAssets.trim(n)
                if (k < T.FX_SHEETS) scope.launch { runCatching { ShikaiAssets.ensure(app, k + 1) } }
            }
            // Azul até o fim do áudio; se as abas ainda estão montando, segura até 300 ms a mais.
            val warming = Warmup.active && !Warmup.done.value
            if (ms >= T.END_MS + held && warming && held < 300) { held = ms - T.END_MS; continue }
            if (ms >= T.END_MS + held) {
                // Sai num esmaecer curto, do azul para o app.
                val fadeStart = withFrameNanos { it }
                while (!finished) {
                    val f = ((withFrameNanos { it } - fadeStart) / 1_000_000f / 220f).coerceIn(0f, 1f)
                    exit = f
                    if (f >= 1f) break
                }
                finish()
            }
        }
    }

    val logo = remember(ready) { ShikaiAssets.base?.let { ShikaiLogo(it.logoMask) } }
    androidx.compose.foundation.layout.Box(
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = 1f - exit }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { finish() },
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val base = ShikaiAssets.base
            if (!ready || base == null || logo == null) { drawRect(Color.Black); return@Canvas }
            drawShikai(frame, base, logo)
        }
        // O nome do app sobre o azul final, na fonte do app.
        androidx.compose.material3.Text(
            "Listonatha",
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = Wordmark, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                fontSize = 46.sp, color = Color.White,
                shadow = androidx.compose.ui.graphics.Shadow(Color(0x66002A66), Offset(0f, 4f), 12f),
            ),
            modifier = Modifier.graphicsLayer {
                alpha = name
                translationY = (1f - name) * 14.dp.toPx()
            },
        )
    }
}

private fun DrawScope.drawShikai(n: Int, base: ShikaiAssets.Base, logo: ShikaiLogo) {
    val w = size.width; val h = size.height; val m = min(w, h)
    drawRect(Color.Black)
    // Papel cobrindo a tela.
    val ps = max(w / base.paper.width, h / base.paper.height)
    val pw = base.paper.width * ps; val ph = base.paper.height * ps
    drawImage(
        base.paper, IntOffset.Zero, IntSize(base.paper.width, base.paper.height),
        IntOffset(((w - pw) / 2).toInt(), ((h - ph) / 2).toInt()), IntSize(pw.toInt(), ph.toInt()), filterQuality = FilterQuality.Low,
    )
    // Logo com centro a 21,6% da altura.
    logo.render(n)
    val ls = min(w / 896f, h / 1150f) * (1 + .014f * T.pulse(n) * T.MOTION)
    drawImage(
        logo.image, IntOffset.Zero, IntSize(ShikaiLogo.W, ShikaiLogo.H),
        IntOffset(((w - 600 * ls) / 2).toInt(), (h * T.LOGO_Y - 80 * ls).toInt()), IntSize((600 * ls).toInt(), (160 * ls).toInt()),
        filterQuality = FilterQuality.Low,
    )
    // Personagem (pixel art: sem suavização) e energia.
    for (layer in 0..1) {
        val energy = layer == 1
        val k = T.at(if (energy) T.ENERGY else T.CHARACTER, n)
        val alpha = T.alpha(k, energy, n)
        if (alpha <= 0f) continue
        val side = T.size(k, energy, n, w, h)
        val cx = Math.round(w / 2 + k.x * m / 100).toFloat()
        val cy = Math.round(h / 2 + k.y * m / 100).toFloat()
        val img: ImageBitmap; val src: IntOffset; val cell: Int
        if (!energy) {
            val pose = T.pose(n)
            img = base.character; cell = T.CHAR_CELL
            src = IntOffset((pose % T.CHAR_COLS) * cell, (pose / T.CHAR_COLS) * cell)
        } else {
            val c = T.cell(n); cell = T.FX_CELL
            if (n >= T.COVER_FRAME) {
                img = ShikaiAssets.impactRow() ?: continue
                src = IntOffset((c - 8) * cell, 0)
            } else {
                img = ShikaiAssets.sheet(T.sheet(n)) ?: continue
                src = IntOffset((c % T.FX_COLS) * cell, (c / T.FX_COLS) * cell)
            }
        }
        rotate(k.a, Offset(cx, cy)) {
            drawImage(
                img, src, IntSize(cell, cell),
                IntOffset(Math.round(cx - side / 2), Math.round(cy - side / 2)), IntSize(side.toInt(), side.toInt()),
                alpha = alpha.coerceIn(0f, 1f),
                filterQuality = if (energy) FilterQuality.Medium else FilterQuality.None,
            )
        }
    }
    if (n == T.FRAMES - 1) drawRect(Color(T.BLUE))
}

/**
 * Som da abertura (shikai_Original.m4a, uma faixa só). Só toca com foco de áudio, no modo normal da campainha;
 * perder o foco (ligação, outro app) para o som. A navegação nunca depende dele.
 */
private class ShikaiAudio(private val ctx: Context) {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private val am = ctx.getSystemService(AudioManager::class.java)

    fun start() {
        runCatching {
            val am = am ?: return
            if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
            if (am.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) return
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setOnAudioFocusChangeListener { if (it < 0) release() }
                .build()
            if (am.requestAudioFocus(req) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
            focus = req
            val afd = ctx.resources.openRawResourceFd(dev.viko.listaanimes.R.raw.shikai)
            val mp = MediaPlayer()
            player = mp
            mp.setAudioAttributes(attrs)
            afd.use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            mp.setOnCompletionListener { release() }
            mp.setOnErrorListener { _, _, _ -> release(); true }
            mp.prepare()
            mp.start()
        }.onFailure { release() }
    }

    fun release() {
        player?.let { runCatching { it.stop() }; runCatching { it.release() } }
        player = null
        focus?.let { f -> runCatching { am?.abandonAudioFocusRequest(f) } }
        focus = null
    }
}

/** Primeira pose do Ichigo (só a célula 0 da folha, sem carregar a folha inteira), para miniaturas. */
private object IchigoThumb {
    @Volatile var bmp: ImageBitmap? = null
    fun load(ctx: Context): ImageBitmap? = bmp ?: runCatching {
        ctx.assets.open("shikai/ichigo_alpha.png").use { input ->
            @Suppress("DEPRECATION")
            val dec = android.graphics.BitmapRegionDecoder.newInstance(input, false)!!
            dec.decodeRegion(android.graphics.Rect(0, 0, T.CHAR_CELL, T.CHAR_CELL), BitmapFactory.Options().apply { inScaled = false })
                .also { dec.recycle() }.asImageBitmap()
        }
    }.getOrNull()?.also { bmp = it }
}

/** O Ichigo parado em pixel art (cartão do tema Bleach). */
@Composable
fun IchigoSprite(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val img = remember { IchigoThumb.load(ctx.applicationContext) } ?: return
    Canvas(modifier) {
        drawImage(img, IntOffset.Zero, IntSize(img.width, img.height), IntOffset.Zero, IntSize(size.width.toInt(), size.height.toInt()), filterQuality = FilterQuality.None)
    }
}
