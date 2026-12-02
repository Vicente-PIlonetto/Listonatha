package dev.viko.listaanimes.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.viko.listaanimes.data.ImageSaver
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.nav.Nav
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Capa ou banner em tela cheia, com zoom de pinça, baixar e compartilhar. */
@Composable
fun ImageViewerScreen(nav: Nav, cover: String, banner: String?, startOnBanner: Boolean, name: String) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var showBanner by remember { mutableStateOf(startOnBanner && banner != null) }
    val url = if (showBanner && banner != null) banner else cover
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    val zoom = rememberTransformableState { z, pan, _ ->
        scale = (scale * z).coerceIn(1f, 5f)
        offset = if (scale == 1f) Offset.Zero else offset + pan * scale
    }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    // Cada mensagem nova reinicia a contagem; nenhuma fica presa na tela.
    androidx.compose.runtime.LaunchedEffect(message) { if (message != null) { delay(2500); message = null } }
    val fileName = name + if (showBanner) "-banner" else ""

    fun save() {
        if (busy) return
        busy = true
        scope.launch {
            val ok = ImageSaver.saveToGallery(ctx, url, fileName)
            message = if (ok) t("Imagem salva na Galeria.") else t("Não foi possível salvar a imagem.")
            busy = false
        }
    }
    val askStorage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save() else message = t("Sem permissão para salvar.")
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            url, null, contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
                .pointerInput(url) { detectTapGestures(onDoubleTap = { scale = 1f; offset = Offset.Zero }) }
                .transformable(zoom)
                .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y },
        )
        IconButton(onClick = nav::back, modifier = Modifier.statusBarsPadding().padding(8.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, t("Voltar"), tint = Color.White)
        }
        message?.let { Box(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 56.dp)) { MessageBar(it) } }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(enabled = !busy, onClick = {
                if (Build.VERSION.SDK_INT < 29) askStorage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save()
            }) { Icon(Icons.Outlined.Download, t("Baixar"), tint = Color.White) }
            IconButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    if (!ImageSaver.share(ctx, url, fileName)) message = t("Não foi possível compartilhar a imagem.")
                    busy = false
                }
            }) { Icon(Icons.Outlined.Share, t("Compartilhar"), tint = Color.White) }
            Spacer(Modifier.weight(1f))
            if (banner != null) {
                Pill(t("Capa"), !showBanner, { showBanner = false })
                Pill(t("Banner"), showBanner, { showBanner = true })
            }
        }
    }
}
