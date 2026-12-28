package dev.viko.listaanimes.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.viko.listaanimes.domain.CropMath
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Enquadramento de uma foto da galeria antes de usar (foto de perfil ou banner):
 * arrastar move, pinçar dá zoom, e a moldura mostra exatamente o que fica.
 * [aspect] = largura / altura da moldura; [outWidth] = largura do arquivo salvo em [target].
 */
@Composable
fun ImageCropDialog(uri: Uri, aspect: Float, outWidth: Int, target: File, shapes: Boolean = false, onDone: (Boolean) -> Unit) {
    // Com [shapes], a pessoa escolhe a proporção; 0 é a da própria foto, e o arquivo não é ampliado além do original.
    var picked by remember { mutableFloatStateOf(0f) }
    val ctx = LocalContext.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(uri) {
        bitmap = withContext(Dispatchers.IO) { runCatching { decodeScaled(ctx, uri, 2048) }.getOrNull() }
        if (bitmap == null) failed = true
    }
    LaunchedEffect(failed) { if (failed) onDone(false) }

    Dialog(onDismissRequest = { onDone(false) }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
            Text(
                t("Arraste e pince para enquadrar"),
                style = MaterialTheme.typography.titleMedium, color = Color.White,
                modifier = Modifier.padding(20.dp),
            )
            if (shapes) Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(t("Inteira") to 0f, "1:1" to 1f, "4:5" to 0.8f, "16:9" to 16 / 9f).forEach { (label, r) ->
                    val on = picked == r
                    Text(
                        label, style = MaterialTheme.typography.labelLarge, color = if (on) Color.Black else Color.White,
                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(if (on) Color.White else Color.White.copy(alpha = 0.14f))
                            .clickable(role = androidx.compose.ui.semantics.Role.RadioButton) { picked = r }.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
            val bmp = bitmap
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (bmp == null) { CatLoader(size = 56.dp); return@BoxWithConstraints }
                val density = LocalDensity.current
                val viewW = with(density) { maxWidth.toPx() }
                val viewH = with(density) { maxHeight.toPx() }
                // Moldura: a maior que cabe com 24 dp de folga, na proporção pedida.
                val margin = with(density) { 24.dp.toPx() }
                val ratio = if (!shapes) aspect else if (picked == 0f) bmp.width / bmp.height.toFloat() else picked
                val frame = CropMath.frame(viewW, viewH, ratio, margin)
                val minScale = CropMath.minScale(bmp.width.toFloat(), bmp.height.toFloat(), frame.w, frame.h)
                var scale by remember(bmp, ratio) { mutableFloatStateOf(minScale) }
                var offX by remember(bmp, ratio) { mutableFloatStateOf(0f) }
                var offY by remember(bmp, ratio) { mutableFloatStateOf(0f) }
                val image = remember(bmp) { bmp.asImageBitmap() }

                Canvas(
                    Modifier.fillMaxSize().pointerInput(bmp, ratio) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(minScale, minScale * 6f)
                            val c = CropMath.clampOffset(offX + pan.x, offY + pan.y, bmp.width * scale, bmp.height * scale, frame.w, frame.h)
                            offX = c.first; offY = c.second
                        }
                    },
                ) {
                    val w = bmp.width * scale; val h = bmp.height * scale
                    val left = viewW / 2 - w / 2 + offX; val top = viewH / 2 - h / 2 + offY
                    drawImage(image, dstOffset = IntOffset(left.toInt(), top.toInt()), dstSize = IntSize(w.toInt(), h.toInt()))
                    // Escurece o que fica de fora da moldura.
                    val r = Rect(Offset(frame.x, frame.y), Size(frame.w, frame.h))
                    val hole = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(r, CornerRadius(16.dp.toPx()))) }
                    clipPath(hole, ClipOp.Difference) { drawRect(Color.Black.copy(alpha = 0.6f)) }
                    drawRoundRect(Color.White, r.topLeft, r.size, CornerRadius(16.dp.toPx()), style = Stroke(1.5.dp.toPx()))
                }

                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                ) {
                    TextButton(onClick = { onDone(false) }) { Text(t("Cancelar"), color = Color.White) }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val src = CropMath.sourceRect(bmp.width, bmp.height, scale, offX, offY, frame.w, frame.h)
                                        val outW = if (shapes) minOf(outWidth, src.width) else outWidth
                                        val outH = (outW / ratio).toInt().coerceAtLeast(1)
                                        val cut = Bitmap.createBitmap(bmp, src.left, src.top, src.width, src.height)
                                        val out = Bitmap.createScaledBitmap(cut, outW, outH, true)
                                        target.outputStream().use { out.compress(if (shapes && out.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, 90, it) }
                                    }.isSuccess
                                }
                                onDone(ok)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.background),
                    ) { Text(t("Usar")) }
                }
            }
        }
    }
}

/** Lê a imagem já reduzida (fotos de câmera têm 4000+ px), respeitando a rotação do EXIF. */
private fun decodeScaled(ctx: Context, uri: Uri, maxSide: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
    val bmp = ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
    val rotation = runCatching {
        ctx.contentResolver.openInputStream(uri)?.use {
            when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } ?: 0
    }.getOrDefault(0)
    if (rotation == 0) return bmp
    val m = android.graphics.Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
}
