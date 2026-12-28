package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Egg
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.BuildConfig
import dev.viko.listaanimes.data.sync.Notifier
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.IntroOverlay
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.Mono
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Ferramentas de teste (7 toques na versão, tela Sobre). Nada aqui altera a lista no AniList:
 * as notificações são de exemplo e a abertura roda por cima da tela.
 */
@Composable
fun DebugSection(nav: dev.viko.listaanimes.ui.nav.Nav) {
    val c = LocalContainer.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val p = AppTheme.palette
    val perks by c.myPerks.collectAsStateWithLifecycle(initialValue = emptySet())
    var intro by remember { mutableStateOf<DebugIntro?>(null) }
    var onboarding by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf("") }
    var sixSeven by remember { mutableStateOf(false) }
    var newYear by remember { mutableStateOf(false) }
    var blocker by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    val curation by c.curation.curation.collectAsStateWithLifecycle(null)

    LaunchedEffect(Unit) {
        val db = c.db.openHelper.readableDatabase.version
        info = listOf(
            "versão" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) ${if (BuildConfig.DEBUG) "debug" else "release"}",
            "commit" to BuildConfig.GIT_COMMIT,
            "banco" to "v$db",
            "conta" to (c.settings.viewerIdNow()?.toString() ?: "-"),
            "notificações" to if (Notifier.hasPermission(ctx)) "permitidas" else "bloqueadas",
            "aparelho" to "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} · SDK ${android.os.Build.VERSION.SDK_INT}",
            "bloqueador automático" to if (dev.viko.listaanimes.domain.AutoBlocker.mayBlock(android.os.Build.MANUFACTURER, android.os.Build.VERSION.SDK_INT)) "pode bloquear (Samsung One UI 6+)" else "não se aplica",
        ).joinToString("\n") { (k, v) -> "$k: $v" }
        history = c.activityHistory.count()
    }

    fun toast(text: String) = android.widget.Toast.makeText(ctx, text, android.widget.Toast.LENGTH_SHORT).show()

    Group(t("Informações")) {
        Text(
            info + "\n" + t("Exclusivos: {0}", perks.joinToString { it.key }.ifEmpty { "-" }) + "\n" +
                (curation?.let { cu -> t("{0} listas, {1} obras, {2} capas de listas personalizadas", cu.lists.size, cu.lists.sumOf { it.items.size }, cu.customListCovers.size) } ?: "-"),
            style = Mono.style(12), color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LinkRow(t("Copiar informações"), sub = t("Para colar num relato de problema."), icon = Icons.Outlined.ContentCopy) {
            ctx.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(android.content.ClipData.newPlainText("Listonatha", info))
            toast(t("Copiado"))
        }
    }

    Group(t("Aberturas")) {
        val pokeOk = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
        DebugIntro.entries.filter { it != DebugIntro.POKE || pokeOk }.forEach { i ->
            LinkRow(i.label, sub = i.sub, icon = Icons.Outlined.Movie) { intro = i }
        }
    }

    Group(t("Ovos de Páscoa")) {
        LinkRow(t("Shinji Hirako"), sub = t("O perfil do personagem, com a Sakanade."), icon = Icons.Outlined.Egg) { nav.character(dev.viko.listaanimes.domain.Sakanade.HIRAKO) }
        LinkRow(t("6 7"), sub = t("Nas obras com nota média 67%, toque 6 vezes na nota."), icon = Icons.Outlined.Egg) { sixSeven = true }
        LinkRow(t("6 7 numa obra de verdade"), sub = t("Abre Tokyo Ghoul √A, que tem 67%."), icon = Icons.Outlined.Egg) { nav.detail(20850) }
        LinkRow(t("Ano novo"), sub = t("Aparece sozinho na primeira abertura de 1º a 7 de janeiro, ou na virada com o app aberto."), icon = Icons.Outlined.Celebration) { newYear = true }
    }

    Group(t("Telas e avisos")) {
        LinkRow(t("Primeiros passos"), sub = t("O que aparece na primeira vez que o app é aberto."), icon = Icons.Outlined.PlayCircle) { onboarding = true }
        LinkRow(t("Aviso do Bloqueador automático"), sub = t("Aparece sozinho em celulares Samsung com One UI 6 ou mais nova."), icon = Icons.Outlined.Shield) { blocker = true }
        val year = java.time.LocalDate.now().year
        LinkRow(t("Retrospectiva de {0}", year), sub = t("Com o que já foi assistido neste ano."), icon = Icons.Outlined.CalendarMonth) { nav.recap(year) }
        LinkRow(t("Retrospectiva de {0}", year - 1), sub = t("Com o ano passado inteiro."), icon = Icons.Outlined.CalendarMonth) { nav.recap(year - 1) }
    }

    Group(t("Notificações de teste")) {
        LinkRow(t("Episódio novo"), sub = t("Com uma obra da sua lista."), icon = Icons.Outlined.Notifications) {
            scope.launch {
                val e = c.lists.observeAll().first().firstOrNull { it.media != null }
                val title = e?.media?.titleRomaji ?: "Listonatha"
                Notifier.postEpisodes(ctx, listOf(Triple(e?.entry?.mediaId ?: 0, title, (e?.entry?.progress ?: 0) + 1)))
            }
        }
        LinkRow(t("Aviso do AniList"), sub = t("Como uma curtida ou resposta."), icon = Icons.Outlined.Notifications) {
            Notifier.postAniList(ctx, listOf(t("Notificação de teste do Listonatha")), id = 4343)
        }
        LinkRow(t("Download de atualização"), sub = t("Fica parado em 42%."), icon = Icons.Outlined.Notifications) { Notifier.updateProgress(ctx, "9.9.9", 42) }
        LinkRow(t("Tirar o download de atualização"), sub = t("Limpa a notificação de cima."), icon = Icons.Outlined.NotificationsOff) { Notifier.clearUpdate(ctx) }
    }

    Group(t("Dados")) {
        LinkRow(t("Atualizar selos agora"), sub = t("Baixa o selos.json de novo, sem esperar a próxima hora."), icon = Icons.Outlined.Refresh) {
            scope.launch { c.selos.refreshIfStale(force = true); toast(t("Selos atualizados")) }
        }
        LinkRow(
            t("Baixar o histórico de novo"),
            sub = t("Apaga as {0} atividades guardadas desta conta; a próxima retrospectiva baixa tudo do AniList.", history ?: 0),
            icon = Icons.Outlined.Refresh,
        ) {
            if (!busy) {
                busy = true
                scope.launch {
                    c.activityHistory.clear()
                    history = c.activityHistory.count()
                    busy = false
                    toast(t("Histórico apagado"))
                }
            }
        }
        LinkRow(t("Desligar as ferramentas de teste"), sub = t("Para voltar, 7 toques na versão, em Sobre."), icon = Icons.Outlined.PowerSettingsNew) {
            scope.launch { c.settings.setDevTools(false) }
        }
    }

    if (sixSeven) dev.viko.listaanimes.ui.components.SixSevenGag { sixSeven = false }
    if (newYear) dev.viko.listaanimes.ui.components.NewYearShow(java.time.LocalDate.now().year + 1) { newYear = false }
    if (blocker) androidx.compose.material3.AlertDialog(
        onDismissRequest = { blocker = false },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { blocker = false }) { Text(t("OK")) } },
        title = { Text(t("Aviso do Bloqueador automático")) },
        text = { AutoBlockerNotice(force = true) },
        containerColor = p.surfaceAlt,
    )
    intro?.let { i ->
        val st = dev.viko.listaanimes.ui.components.LocalSettings.current
        Dialog(onDismissRequest = { intro = null }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            Box(Modifier.fillMaxSize().background(p.background)) {
                IntroOverlay(
                    supporter = i == DebugIntro.FULL, onDone = { intro = null }, sound = st.introSound,
                    poke = i == DebugIntro.POKE, shikai = i == DebugIntro.SHIKAI, lalala = i == DebugIntro.LALALA,
                )
            }
        }
    }
    if (onboarding) Dialog(onDismissRequest = { onboarding = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        OnboardingScreen(preview = true) { onboarding = false }
    }
}

/** Todas as aberturas tocam pelo mesmo caminho da abertura de verdade. */
private enum class DebugIntro(val label: String, val sub: String) {
    SHORT(t("Mimi, curta"), t("A que todo mundo vê.")),
    FULL(t("Mimi, completa"), t("Dos apoiadores.")),
    POKE(t("Poke"), t("Do tema da Poke.")),
    SHIKAI(t("Shikai"), t("Do tema Bleach.")),
    LALALA(t("Lalala"), t("1 chance em 10.000 a cada abertura.")),
}
