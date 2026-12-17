package dev.viko.listaanimes.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

/** Baixa capas e banners para a Galeria ou para compartilhar com outro app. */
object ImageSaver {
    private fun ext(url: String) = if (url.substringBefore('?').endsWith(".png", true)) "png" else "jpg"
    private fun mime(url: String) = if (ext(url) == "png") "image/png" else "image/jpeg"

    /** Rede lenta ou parada não pode prender o botão: desiste depois de [TIMEOUT_MS]. */
    private suspend fun download(url: String): ByteArray = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as java.net.HttpURLConnection
        conn.connectTimeout = TIMEOUT_MS; conn.readTimeout = TIMEOUT_MS
        try {
            if (conn.responseCode != 200) error("HTTP ${conn.responseCode}")
            conn.inputStream.use { it.readBytes() }
        } finally { conn.disconnect() }
    }

    /** Como runCatching, mas sem engolir o cancelamento (sair da tela no meio do download). */
    private inline fun attempt(block: () -> Unit): Boolean = try { block(); true } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { false }

    private const val TIMEOUT_MS = 15_000

    /** Grava em Pictures/Listonatha. Antes do Android 10 precisa da permissão de armazenamento (pedida pela tela). */
    suspend fun saveToGallery(ctx: Context, url: String, name: String): Boolean = attempt {
        val bytes = download(url)
        withContext(Dispatchers.IO) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$name.${ext(url)}")
                put(MediaStore.Images.Media.MIME_TYPE, mime(url))
                if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Listonatha")
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: error("insert")
            ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }
        }
    }

    suspend fun share(ctx: Context, url: String, name: String): Boolean = attempt {
        val bytes = download(url)
        val file = withContext(Dispatchers.IO) {
            File(ctx.cacheDir, "compartilhar").apply { mkdirs() }.let { dir ->
                File(dir, "$name.${ext(url)}").apply { writeBytes(bytes) }
            }
        }
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".arquivos", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime(url)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            // O menu de compartilhar só repassa a permissão (e mostra a prévia) com o ClipData.
            clipData = android.content.ClipData.newRawUri("", uri)
        }
        ctx.startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
}
