package dev.viko.listaanimes.ui.components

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
import androidx.compose.material3.AlertDialog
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

/** Botão de imagem: escolhe uma foto (enviada ao serviço de imagens, com o aviso à vista) ou cola um link. */
@Composable
fun ImageInsertButton(enabled: Boolean = true, onBusy: (Boolean) -> Unit = {}, onLink: (String) -> Unit) {
    val ctx = LocalContext.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val insert by rememberUpdatedState(onLink)
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var link by remember { mutableStateOf("") }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true; onBusy(true)
            try {
                val url = ImageHost.upload(ctx.applicationContext, uri)
                if (url != null) insert(url) else { failed = true; open = true }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { failed = true; open = true } finally { busy = false; onBusy(false) }
        }
    }
    IconButton(onClick = { failed = false; link = ""; open = true }, enabled = enabled && !busy) {
        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = p.accent, strokeWidth = 2.dp)
        else Icon(Icons.Outlined.AddPhotoAlternate, t("Adicionar imagem"), tint = p.textSecondary)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false }, shape = themeShape(), containerColor = p.surfaceSolid,
        title = { Text(t("Adicionar imagem")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (failed) Text(t("Não foi possível enviar a imagem. Tente de novo ou cole um link."), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Text(
                    t("O AniList não guarda fotos. A que você escolher vai para o {0}, onde fica pública e não pode ser apagada pelo app. O local da foto é removido antes.", ImageHost.NAME),
                    style = MaterialTheme.typography.bodyMedium, color = p.textSecondary,
                )
                OutlinedTextField(link, { link = it }, singleLine = true, placeholder = { Text(t("Ou cole o link de uma imagem")) }, shape = themeShape(4.dp), modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            val ready = ComposeRules.imageLink(link)
            if (link.isBlank()) TextButton(onClick = { open = false; pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text(t("Escolher foto"), color = p.accent) }
            else TextButton(enabled = ready != null, onClick = { ready?.let(insert); open = false }) { Text(t("Usar link"), color = if (ready != null) p.accent else p.textTertiary) }
        },
        dismissButton = { Row { TextButton(onClick = { open = false }) { Text(t("Cancelar"), color = p.textSecondary) } } },
    )
}

/** Compartilha um endereço pelo menu do Android. */
fun shareLink(ctx: android.content.Context, url: String) {
    val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, url)
    ctx.startActivity(android.content.Intent.createChooser(i, null))
}
