package dev.viko.listaanimes.data.api

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import dev.viko.listaanimes.domain.ComposeRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

/**
 * Hospedagem das imagens das postagens. O AniList só aceita endereços, então a foto vai para o catbox.moe, sem conta.
 * Ela fica pública e não dá para apagar pelo app: quem chama avisa antes. A foto é regravada, sem local nem dados da câmera.
 */
object ImageHost {
    const val NAME = "catbox.moe"
    private const val SIDE = 2048
    private const val MAX_GIF = 15 * 1024 * 1024
    private val http by lazy { OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).writeTimeout(90, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build() }

    /** Endereço da imagem; null se não deu certo. */
    suspend fun upload(ctx: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val (bytes, ext) = read(ctx, uri) ?: return@withContext null
            val type = (if (ext == "jpg") "image/jpeg" else "image/$ext").toMediaType()
            val body = MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("reqtype", "fileupload")
                .addFormDataPart("fileToUpload", "image.$ext", bytes.toRequestBody(type)).build()
            http.newCall(Request.Builder().url("https://catbox.moe/user/api.php").post(body).build()).execute().use { r ->
                if (r.isSuccessful) ComposeRules.hostLink(r.body?.string()) else null
            }
        } catch (_: java.io.IOException) { null }
    }

    private fun read(ctx: Context, uri: Uri): Pair<ByteArray, String>? {
        // GIF vai como está, para continuar animado.
        if (ctx.contentResolver.getType(uri) == "image/gif") {
            val b = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            return if (b.size <= MAX_GIF) b to "gif" else null
        }
        val bmp = decode(ctx, uri) ?: return null
        val png = bmp.hasAlpha()
        val out = ByteArrayOutputStream()
        bmp.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, out)
        bmp.recycle()
        return out.toByteArray() to if (png) "png" else "jpg"
    }

    private fun decode(ctx: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= 28) return ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { d, info, _ ->
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val k = maxOf(info.size.width, info.size.height) / SIDE.toFloat()
            if (k > 1f) d.setTargetSize((info.size.width / k).toInt().coerceAtLeast(1), (info.size.height / k).toInt().coerceAtLeast(1))
        }
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, size) }
        var sample = 1
        while (maxOf(size.outWidth, size.outHeight) / sample > SIDE) sample *= 2
        return ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }
}
