package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.viko.listaanimes.i18n.AppLanguage
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.ui.theme.AppTheme

/** Termos de uso em tela cheia: português para PT-BR, inglês para os outros idiomas (vêm de docs/legal). */
@Composable
fun TermsDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val text = remember {
        val file = if (I18n.lang == AppLanguage.PT_BR) "TERMOS.md" else "TERMS.md"
        runCatching { ctx.assets.open(file).bufferedReader().use { it.readText() } }.getOrDefault("")
    }
    val p = AppTheme.palette
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(p.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
            Column(Modifier.fillMaxSize()) {
                IconButton(onClick = onDismiss, modifier = Modifier.padding(4.dp)) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = p.text)
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 32.dp)) {
                    MarkdownView(text)
                }
            }
        }
    }
}
