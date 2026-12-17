package dev.viko.listaanimes.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.data.CrashReporter
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme

/** Abre o email do relatório com o tema, o destaque e a conta atuais. */
@Composable
fun rememberReportSender(): (crash: String?, note: String) -> Boolean {
    val ctx = LocalContext.current
    val c = LocalContainer.current
    val s = LocalSettings.current
    val profile by remember { c.media.observeCache("profile", dev.viko.listaanimes.data.repo.Profile.serializer()) }.collectAsStateWithLifecycle(null)
    return { crash, note -> CrashReporter.send(ctx, CrashReporter.info(ctx, s.theme.name, s.accent.name, profile?.name), crash, note) }
}

/** Na abertura, se o app fechou da última vez: oferece mandar o relatório (com o que a pessoa estava fazendo). */
@Composable
fun CrashReportPrompt() {
    val ctx = LocalContext.current
    var crash by remember { mutableStateOf(CrashReporter.pending(ctx)) }
    val c = crash ?: return
    ReportDialog(
        title = t("O app fechou inesperadamente"),
        intro = t("Quer mandar o relatório do erro para o desenvolvedor? Abre o seu app de email, e você vê tudo antes de enviar."),
        crash = c,
        onDone = { CrashReporter.dismiss(ctx); crash = null },
    )
}

/** Envio manual (Sobre): manda o último crash, se houver, e o registro recente. */
@Composable
fun ReportDialog(title: String, intro: String, crash: String?, onDone: () -> Unit) {
    val send = rememberReportSender()
    var note by remember { mutableStateOf("") }
    var noEmailApp by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(title) },
        text = {
            Column {
                Text(intro, style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    note, { note = it.take(2000) }, modifier = Modifier.padding(top = 12.dp),
                    placeholder = { Text(t("O que você estava fazendo? (opcional)")) }, minLines = 2,
                )
                if (noEmailApp) Text(t("Nenhum app de email encontrado."), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = { if (send(crash, note)) onDone() else noEmailApp = true }) { Text(t("Enviar por email"), color = AppTheme.palette.accent) }
        },
        dismissButton = { TextButton(onClick = onDone) { Text(t("Agora não")) } },
        shape = RoundedCornerShape(6.dp),
    )
}
