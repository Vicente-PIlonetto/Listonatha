package dev.viko.listaanimes.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import dev.viko.listaanimes.domain.ListCover
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch
import java.io.File

/** Uma opção de capa tirada de uma obra (capa ou banner). */
data class CoverChoice(val url: String, val mediaId: Int, val wide: Boolean)

/**
 * Desenha a capa escolhida (foto da galeria da conta ativa ou URL de uma obra). Sem capa, ou com o arquivo
 * sumido, desenha [fallback] (a pilha de capas de antes).
 */
@Composable
fun ListCoverImage(cover: ListCover?, modifier: Modifier = Modifier, fallback: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val account by LocalContainer.current.settings.viewerId.collectAsStateWithLifecycle(null)
    val model = remember(cover, account) {
        val file = cover?.galleryFile?.let { n -> account?.let { File(ctx.filesDir, "curation/$it/$n") } }?.takeIf { it.exists() }
        when {
            file != null -> coil3.request.ImageRequest.Builder(ctx).data(file)
                .memoryCacheKey("lc-${file.name}-${file.lastModified()}").diskCacheKey("lc-${file.name}-${file.lastModified()}").build()
            cover?.url != null -> cover.url
            else -> null
        }
    }
    if (model == null) { fallback(); return }
    AsyncImage(model, null, contentScale = ContentScale.Crop, modifier = modifier.background(AppTheme.palette.surfaceAlt))
}

/**
 * Escolher a capa de uma lista: foto do aparelho (com o mesmo recorte da foto de perfil) ou a capa/banner de uma
 * obra da lista. [onPick] recebe null para remover. A foto recortada vai para a pasta da conta ativa.
 */
@Composable
fun ListCoverPicker(
    title: String, choices: List<CoverChoice>, hasCover: Boolean, onPick: (ListCover?) -> Unit, onDismiss: () -> Unit,
    aspect: Float = 1.6f, outWidth: Int = 1200, hint: String? = null,
) {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    var crop by remember { mutableStateOf<android.net.Uri?>(null) }
    var target by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { target = c.curation.newCoverFile(); if (target != null) crop = uri }
    }
    crop?.let { u ->
        val f = target!!
        ImageCropDialog(u, aspect = aspect, outWidth = outWidth, target = f) { ok ->
            crop = null
            if (ok) { onPick(ListCover(galleryFile = f.name)); onDismiss() } else f.delete()
        }
    }
    FullScreenPanel(title, onBack = onDismiss) {
        LazyVerticalGrid(
            GridCells.Adaptive(104.dp), Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinkRow(t("Escolher foto do aparelho"), icon = Icons.Outlined.Image) {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    if (hasCover) LinkRow(t("Remover capa"), icon = Icons.Outlined.Delete) { onPick(null); onDismiss() }
                    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 8.dp))
                    else Text(
                        if (choices.isEmpty()) t("Adicione obras à lista para usar a capa ou o banner de uma delas.")
                        else t("Ou use a capa ou o banner de uma obra da lista:"),
                        style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            items(choices, key = { it.url }) { ch ->
                AsyncImage(
                    ch.url, t("Usar esta imagem"), contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(if (ch.wide) 1.6f else 2f / 3f).clip(RoundedCornerShape(10.dp))
                        .background(p.surfaceAlt).pressable(onClick = { onPick(ListCover(url = ch.url, mediaId = ch.mediaId)); onDismiss() }),
                )
            }
        }
    }
}

/** Mosaico de até 4 capas para listas sem capa escolhida. */
@Composable
fun CoverMosaic(urls: List<String?>, modifier: Modifier = Modifier) {
    val p = AppTheme.palette
    Box(modifier.background(p.surfaceAlt)) {
        val shown = urls.filterNotNull().take(4)
        if (shown.isEmpty()) androidx.compose.material3.Icon(
            Icons.AutoMirrored.Filled.List, null, tint = p.textTertiary,
            modifier = Modifier.padding(12.dp).align(androidx.compose.ui.Alignment.Center),
        )
        else androidx.compose.foundation.layout.Row(Modifier.fillMaxSize()) {
            shown.forEach { u -> AsyncImage(u, null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize()) }
        }
    }
}
