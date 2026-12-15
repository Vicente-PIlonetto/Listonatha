package dev.viko.listaanimes.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.data.update.ApkInstaller
import dev.viko.listaanimes.domain.ApkCheckException
import dev.viko.listaanimes.domain.ApkProblem
import dev.viko.listaanimes.domain.ReleaseInfo
import dev.viko.listaanimes.domain.UpdateDecision
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.nav.LocalContainer
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Estado do download/instalação de uma atualização. */
private sealed interface InstallState {
    data object Idle : InstallState
    data class Downloading(val progress: Float) : InstallState
    data class Failed(val message: String) : InstallState
}

/**
 * Procura atualização ao abrir o app. Até 3 versões atrás: aviso (no máximo um por dia).
 * Mais que isso: tela que só sai atualizando. Sem internet nunca bloqueia (ver UpdateChecker).
 */
@Composable
fun UpdateGate() {
    val c = LocalContainer.current
    val decision by c.updates.decision.collectAsStateWithLifecycle()
    var dialogAllowed by remember { mutableStateOf(false) }
    var dismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val d = c.updates.check()
        val today = LocalDate.now().toEpochDay()
        if (d is UpdateDecision.Optional && c.settings.updateDialogDay() != today) {
            c.settings.setUpdateDialogDay(today)
            dialogAllowed = true
        }
    }
    when (val d = decision) {
        is UpdateDecision.Required -> UpdateRequiredScreen(d)
        is UpdateDecision.Optional -> if (dialogAllowed && !dismissed) UpdateDialog(d, onLater = { dismissed = true })
        UpdateDecision.UpToDate -> {}
    }
}

private const val RELEASES_PAGE = "https://github.com/Vicente-PIlonetto/Listonatha/releases/latest"

/** Baixa, confere e instala; devolve (estado, ação de atualizar). */
@Composable
private fun rememberInstaller(release: ReleaseInfo): Pair<InstallState, () -> Unit> {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installer = remember { ApkInstaller(ctx.applicationContext) }
    var state by remember { mutableStateOf<InstallState>(InstallState.Idle) }
    val start: () -> Unit = start@{
        if (state is InstallState.Downloading) return@start
        if (release.apkUrl == null) { state = InstallState.Failed(t("Esta versão não tem APK para baixar. Baixe pela página de releases.")); return@start }
        if (!installer.canInstall()) { installer.openInstallPermission(); return@start }
        scope.launch {
            state = InstallState.Downloading(0f)
            state = runCatching {
                val (file, sha) = installer.download(release) { state = InstallState.Downloading(it) }
                installer.verify(file, sha, release).getOrThrow()
                installer.install(file)
                InstallState.Idle
            }.getOrElse { e ->
                InstallState.Failed(
                    when ((e as? ApkCheckException)?.problem) {
                        ApkProblem.SIGNATURE -> t("O arquivo baixado não tem a assinatura do Listonatha. Nada foi instalado.")
                        ApkProblem.VERSION -> t("O arquivo baixado não é mais novo que esta versão. Nada foi instalado.")
                        ApkProblem.CHECKSUM -> t("O arquivo baixado está corrompido. Nada foi instalado.")
                        else -> t("Não foi possível baixar a atualização. Verifique a conexão e tente de novo.")
                    },
                )
            }
        }
    }
    return state to start
}

@Composable
fun UpdateDialog(d: UpdateDecision.Optional, onLater: () -> Unit) {
    val (state, update) = rememberInstaller(d.latest)
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(t("Versão {0} disponível", d.latest.version.toString())) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                ReleaseNotesView(d.latest.notes)
                InstallStatus(state)
            }
        },
        confirmButton = { TextButton(onClick = update, enabled = state !is InstallState.Downloading) { Text(t("Atualizar")) } },
        dismissButton = { TextButton(onClick = onLater) { Text(t("Depois")) } },
        shape = RoundedCornerShape(6.dp),
    )
}

@Composable
fun UpdateRequiredScreen(d: UpdateDecision.Required) {
    val p = AppTheme.palette
    val activity = LocalContext.current as? android.app.Activity
    val (state, update) = rememberInstaller(d.latest)
    BackHandler { activity?.finish() }
    // O app por baixo nem é montado enquanto bloqueado (MainActivity), então toques e TalkBack ficam só aqui.
    Box(Modifier.fillMaxSize().background(p.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Spacer(Modifier.height(24.dp))
            Text(t("Esta versão é antiga demais"), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(t("Você está {0} versões atrás. Atualize para continuar usando o Listonatha.", d.behind), color = p.textSecondary)
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text(t("Novidades da {0}", d.latest.version.toString()), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
                ReleaseNotesView(d.latest.notes)
            }
            InstallStatus(state)
            Button(
                onClick = update, enabled = state !is InstallState.Downloading,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                shape = RoundedCornerShape(6.dp),
            ) { Text(t("Atualizar")) }
        }
    }
}

@Composable
private fun InstallStatus(state: InstallState) {
    when (state) {
        is InstallState.Downloading -> Column(Modifier.padding(top = 12.dp), horizontalAlignment = Alignment.Start) {
            Text(t("Baixando… {0}%", (state.progress * 100).toInt()), style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = AppTheme.palette.accent)
        }
        is InstallState.Failed -> Column(Modifier.padding(top = 12.dp)) {
            Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            // Saída que sempre funciona: baixar pela página de versões no navegador.
            val uri = androidx.compose.ui.platform.LocalUriHandler.current
            TextButton(onClick = { runCatching { uri.openUri(RELEASES_PAGE) } }) { Text(t("Abrir página de versões")) }
        }
        InstallState.Idle -> {}
    }
}

/** Notas da release no idioma do app: a seção desse idioma, ou traduzida no aparelho (mostra o original até terminar). */
@Composable
private fun ReleaseNotesView(body: String) {
    val notes = androidx.compose.runtime.remember(body) { dev.viko.listaanimes.domain.ReleaseNotes.pick(body, dev.viko.listaanimes.i18n.I18n.lang.tag) }
    if (notes.text.isBlank()) return
    val shown by androidx.compose.runtime.produceState(notes.text, notes) {
        val from = dev.viko.listaanimes.ui.components.TextTranslator.mlkit(notes.lang) ?: return@produceState
        val to = dev.viko.listaanimes.ui.components.TextTranslator.mlkit(dev.viko.listaanimes.i18n.I18n.lang.tag) ?: return@produceState
        runCatching { dev.viko.listaanimes.ui.components.TextTranslator.translate(notes.text, from, to) }.onSuccess { value = it }
    }
    MarkdownView(shown)
}
