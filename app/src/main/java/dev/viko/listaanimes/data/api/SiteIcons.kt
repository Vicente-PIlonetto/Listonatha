package dev.viko.listaanimes.data.api

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.viko.listaanimes.domain.Connectors
import dev.viko.listaanimes.domain.SiteIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Ícone do site de cada conector, guardado no aparelho. O pedido vai direto ao site cadastrado, sem passar por
 * serviço de terceiros, e sem nada do AniList.
 */
object SiteIcons {
    private const val MAX_BYTES = 2_000_000L
    private const val SIDE = 192

    private val http = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS).build()
    private val lock = Mutex()

    /** Sites sem ícone que dê para usar: não insiste até o app abrir de novo. */
    private val missing = HashSet<String>()

    fun cached(ctx: Context, template: String): File? = file(ctx, template).takeIf { it.exists() }

    fun forget(ctx: Context, template: String) { file(ctx, template).delete() }

    suspend fun get(ctx: Context, template: String): File? = withContext(Dispatchers.IO) {
        lock.withLock {
            cached(ctx, template)?.let { return@withLock it }
            val host = Connectors.host(template)
            if (host.isBlank() || host in missing) return@withLock null
            val root = template.trim().substringBefore("://") + "://" + template.trim().substringAfter("://").substringBefore('/').substringBefore('?') + "/"
            val page = fetch(root)
            val icon = SiteIcon.candidates(page?.second?.decodeToString().orEmpty(), page?.first ?: root).take(5)
                .firstNotNullOfOrNull { url -> fetch(url)?.second?.let(::decode) }
            if (icon == null) { missing += host; return@withLock null }
            val out = file(ctx, template).apply { parentFile?.mkdirs() }
            // Grava à parte e troca no fim: um arquivo pela metade nunca vira ícone.
            val part = File(out.path + ".part")
            part.outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
            if (part.renameTo(out)) out else null
        }
    }

    private fun file(ctx: Context, template: String) =
        File(ctx.filesDir, "site-icons/" + Connectors.host(template).lowercase().replace(Regex("[^a-z0-9.-]"), "_") + ".png")

    /** Endereço final (depois de redirecionar) e conteúdo. */
    private fun fetch(url: String): Pair<String, ByteArray>? = runCatching {
        val req = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36").build()
        http.newCall(req).execute().use { r ->
            val source = r.body?.source()
            if (!r.isSuccessful || source == null) return null
            source.request(MAX_BYTES)
            r.request.url.toString() to source.buffer.readByteArray(minOf(source.buffer.size, MAX_BYTES))
        }
    }.getOrNull()

    private fun decode(bytes: ByteArray): Bitmap? = runCatching {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, size)
        if (size.outWidth < 16 || size.outHeight < 16) return null
        var sample = 1
        while (minOf(size.outWidth, size.outHeight) / (sample * 2) >= SIDE) sample *= 2
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()
}

/** Ícone do site do conector, buscado uma vez; null enquanto não veio ou quando a pessoa já escolheu uma imagem ([needed] = false). */
@Composable
fun rememberSiteIcon(template: String, needed: Boolean): File? {
    val ctx = LocalContext.current.applicationContext
    val host = Connectors.host(template)
    var icon by remember(host) { mutableStateOf(SiteIcons.cached(ctx, template)) }
    LaunchedEffect(host, needed) { if (needed && icon == null) icon = SiteIcons.get(ctx, template) }
    return icon.takeIf { needed }
}
