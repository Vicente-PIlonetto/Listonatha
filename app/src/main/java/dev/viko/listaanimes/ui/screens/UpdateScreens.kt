package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.buttonGlow
import dev.viko.listaanimes.ui.components.panel
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.domain.DownloadState
import dev.viko.listaanimes.domain.ReleaseInfo
import dev.viko.listaanimes.domain.UpdateDecision
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.MarkdownView
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.nav.LocalContainer
import java.time.LocalDate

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

/** O que a tela mostra do download (que vive no app, em [dev.viko.listaanimes.data.update.UpdateDownloads]). */
private sealed interface InstallView {
    data object Idle : InstallView
    data class Downloading(val percent: Int?, val doneMb: String, val totalMb: String?) : InstallView
    data object Ready : InstallView
    data class Failed(val message: String) : InstallView
}

private fun mb(bytes: Long) = "%.1f".format(bytes / 1_048_576.0)

/** Estado do download desta versão e a ação de atualizar (baixar, ou instalar se já está pronto). */
@Composable
private fun rememberInstaller(release: ReleaseInfo): Pair<InstallView, () -> Unit> {
    val c = LocalContainer.current
    val download by c.downloads.state.collectAsStateWithLifecycle()
    val installFailure by dev.viko.listaanimes.data.update.InstallEvents.failure.collectAsStateWithLifecycle()
    var noApk by remember { mutableStateOf(false) }
    val view = if (noApk) InstallView.Failed(t("Esta versão não tem APK para baixar. Baixe pela página de releases.")) else if (installFailure != null) InstallView.Failed(installFailure!!) else when (val d = download) {
        is DownloadState.Downloading -> InstallView.Downloading(d.percent.takeIf { d.total > 0 }, mb(d.done), d.total.takeIf { it > 0 }?.let(::mb))
        is DownloadState.Ready -> InstallView.Ready
        is DownloadState.Failed -> InstallView.Failed(dev.viko.listaanimes.data.update.UpdateDownloads.failureText(d.problem))
        DownloadState.Idle -> InstallView.Idle
    }
    val start: () -> Unit = start@{
        if (release.apkUrl == null) { noApk = true; return@start }
        if (!c.downloads.canInstall()) { c.downloads.openInstallPermission(); return@start }
        c.downloads.start(release)
    }
    return view to start
}

@Composable
fun UpdateDialog(d: UpdateDecision.Optional, onLater: () -> Unit) {
    // Tester com estável e teste novas: escolhe qual baixar (começa na estável, a mais segura).
    var chosen by remember(d) { mutableStateOf(d.stable ?: d.latest) }
    val (state, update) = rememberInstaller(chosen)
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text(t("Versão {0} disponível", chosen.version.toString())) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                d.stable?.let { stable ->
                    Text(t("Qual versão você quer baixar?"), style = MaterialTheme.typography.bodyMedium)
                    listOf(stable to t("Estável {0}", stable.version.toString()), d.latest to t("Beta {0}", d.latest.version.toString())).forEach { (r, label) ->
                        Row(
                            Modifier.fillMaxWidth().clickable(enabled = state !is InstallView.Downloading) { chosen = r }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            androidx.compose.material3.RadioButton(selected = chosen == r, onClick = { chosen = r }, enabled = state !is InstallView.Downloading)
                            Column {
                                Text(label, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    if (r.prerelease) t("Novidades antes de todo mundo; pode ter bugs.") else t("A versão que todo mundo usa."),
                                    style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                ReleaseNotesView(chosen.notes)
                InstallStatus(state)
            }
        },
        confirmButton = {
            TextButton(onClick = update, enabled = state !is InstallView.Downloading) { Text(if (state is InstallView.Ready) t("Instalar") else t("Atualizar")) }
        },
        // Baixando: fechar não cancela, o download segue com o progresso na notificação.
        dismissButton = { TextButton(onClick = onLater) { Text(if (state is InstallView.Downloading) t("Continuar em segundo plano") else t("Depois")) } },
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
                onClick = update, enabled = state !is InstallView.Downloading,
                modifier = Modifier.fillMaxWidth().height(48.dp).buttonGlow(state !is InstallView.Downloading),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                shape = dev.viko.listaanimes.ui.components.themeShape(6.dp),
            ) { Text(if (state is InstallView.Ready) t("Instalar") else t("Atualizar")) }
        }
    }
}

@Composable
private fun InstallStatus(state: InstallView) {
    when (state) {
        is InstallView.Downloading -> Column(Modifier.padding(top = 12.dp), horizontalAlignment = Alignment.Start) {
            Text(
                when {
                    state.percent != null && state.totalMb != null -> t("Baixando… {0}% · {1} de {2} MB", state.percent, state.doneMb, state.totalMb)
                    else -> t("Baixando… {0} MB", state.doneMb)
                },
                style = MaterialTheme.typography.bodySmall,
            )
            if (state.percent != null) LinearProgressIndicator(progress = { state.percent / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = AppTheme.palette.accent)
            else LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), color = AppTheme.palette.accent)
        }
        InstallView.Ready -> Column(Modifier.padding(top = 12.dp)) {
            Text(t("Baixada e conferida. Toque em Instalar."), style = MaterialTheme.typography.bodySmall)
            AutoBlockerNotice()
        }
        is InstallView.Failed -> Column(Modifier.padding(top = 12.dp)) {
            Text(state.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            AutoBlockerNotice()
            // Saída que sempre funciona: baixar pela página de versões no navegador.
            val uri = androidx.compose.ui.platform.LocalUriHandler.current
            TextButton(onClick = { runCatching { uri.openUri(RELEASES_PAGE) } }) { Text(t("Abrir página de versões")) }
        }
        InstallView.Idle -> {}
    }
}

/** Samsung com One UI 6+: o Bloqueador automático pode recusar a instalação sem explicar nada. */
@Composable
internal fun AutoBlockerNotice(force: Boolean = false) {
    // force: prévia na tela de teste, para ver o aviso em qualquer celular.
    if (!force && !dev.viko.listaanimes.domain.AutoBlocker.mayBlock(android.os.Build.MANUFACTURER, android.os.Build.VERSION.SDK_INT)) return
    val ctx = LocalContext.current
    Column(
        Modifier.padding(top = 8.dp).fillMaxWidth()
            .panel(6.dp).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(t("Celular Samsung?"), style = MaterialTheme.typography.labelLarge)
        Text(
            t("Se a instalação não começar ou falhar, o Bloqueador automático pode estar ligado. Desligue em Configurações → Segurança e privacidade → Bloqueador automático, atualize e ligue de novo se quiser."),
            style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary,
        )
        TextButton(
            onClick = {
                runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .recoverCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
            },
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp),
        ) { Text(t("Abrir configurações de segurança")) }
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
