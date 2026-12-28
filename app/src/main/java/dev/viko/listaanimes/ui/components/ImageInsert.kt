package dev.viko.listaanimes.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.data.api.ImageHost
import dev.viko.listaanimes.domain.ComposeRules
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Botão de imagem: escolhe uma foto, corta e envia ao serviço de imagens (com o aviso à vista), ou cola um link. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ImageInsertButton(enabled: Boolean = true, onBusy: (Boolean) -> Unit = {}, onLink: (String) -> Unit) {
    val ctx = LocalContext.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val insert by rememberUpdatedState(onLink)
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf<String?>(null) }
    var crop by remember { mutableStateOf<Uri?>(null) }
    fun send(uri: Uri) = scope.launch {
        busy = true; onBusy(true)
        try {
            val url = ImageHost.upload(ctx.applicationContext, uri)
            if (url != null) insert(url) else { failed = true; open = true }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { failed = true; open = true } finally { busy = false; onBusy(false) }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        // GIF vai inteiro: cortar deixaria só o primeiro quadro.
        if (uri != null) if (ctx.contentResolver.getType(uri) == "image/gif") send(uri) else crop = uri
    }
    IconButton(onClick = { failed = false; link = null; open = true }, enabled = enabled && !busy) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = p.accent, strokeWidth = 2.dp)
        else Icon(Icons.Outlined.AddPhotoAlternate, t("Adicionar imagem"), tint = p.textSecondary)
    }
    crop?.let { u ->
        val cut = remember(u) { File(ctx.cacheDir, "post_image") }
        ImageCropDialog(u, aspect = 1f, outWidth = 2048, target = cut, shapes = true) { ok -> crop = null; if (ok) send(Uri.fromFile(cut)) }
    }
    if (open) ModalBottomSheet(
        onDismissRequest = { open = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp), containerColor = p.surfaceSolid, contentColor = p.text, dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(t("Adicionar imagem"), style = MaterialTheme.typography.titleLarge)
            if (failed) Text(t("Não foi possível enviar a imagem. Tente de novo ou cole um link."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            Row(
                Modifier.fillMaxWidth().clip(themeShape(8.dp)).background(p.accent)
                    .clickable(role = Role.Button) { open = false; pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.PhotoLibrary, null, tint = p.background, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(t("Escolher da galeria"), style = MaterialTheme.typography.titleMedium, color = p.background)
                    Text(t("Dá para cortar antes de enviar."), style = MaterialTheme.typography.bodySmall, color = p.background.copy(alpha = 0.8f))
                }
            }
            Text(
                t("A foto vai para o {0} e fica pública: o app não consegue apagar depois. O local é removido antes.", ImageHost.NAME),
                style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
            )
            ThinDivider()
            val typed = link
            if (typed == null) Row(
                Modifier.fillMaxWidth().clip(themeShape(8.dp)).clickable(role = Role.Button) { link = "" }.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Link, null, tint = p.textSecondary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(18.dp))
                Text(t("Colar um link"), style = MaterialTheme.typography.bodyLarge)
            } else {
                val ready = ComposeRules.imageLink(typed)
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(typed, { link = it }, singleLine = true, placeholder = { Text("https://") }, shape = themeShape(4.dp), modifier = Modifier.weight(1f).focusRequester(focus))
                    TextButton(enabled = ready != null, onClick = { ready?.let(insert); open = false }) { Text(t("Usar"), color = if (ready != null) p.accent else p.textTertiary) }
                }
            }
        }
    }
}

/** Compartilha um endereço pelo menu do Android. */
fun shareLink(ctx: android.content.Context, url: String) {
    val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, url)
    ctx.startActivity(android.content.Intent.createChooser(i, null))
}
