package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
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
    var intro by remember { mutableStateOf<Boolean?>(null) }
    var pokeIntro by remember { mutableStateOf(false) }
    var shikaiIntro by remember { mutableStateOf(false) }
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

    Group(t("Notificações de teste")) {
        LinkRow(t("Episódio novo"), icon = Icons.Outlined.Notifications) {
            scope.launch {
                val e = c.lists.observeAll().first().firstOrNull { it.media != null }
                val title = e?.media?.titleRomaji ?: "Listonatha"
                Notifier.postEpisodes(ctx, listOf(Triple(e?.entry?.mediaId ?: 0, title, (e?.entry?.progress ?: 0) + 1)))
            }
        }
        LinkRow(t("Aviso do AniList"), icon = Icons.Outlined.Notifications) {
            Notifier.postAniList(ctx, listOf(t("Notificação de teste do Listonatha")), id = 4343)
        }
        LinkRow(t("Download de atualização"), icon = Icons.Outlined.Notifications) { Notifier.updateProgress(ctx, "9.9.9", 42) }
        LinkRow(t("Limpar notificação de atualização")) { Notifier.clearUpdate(ctx) }
    }

    Group(t("Abertura")) {
        LinkRow(t("Ver a abertura curta"), icon = Icons.Outlined.Movie) { intro = false }
        LinkRow(t("Ver a abertura completa (apoiadores)"), icon = Icons.Outlined.Movie) { intro = true }
        LinkRow(t("Ver a abertura Shikai"), icon = Icons.Outlined.Movie) { shikaiIntro = true }
        // Coisas da Poke: só para quem tem o selo do #1 apoiador (o dev tem todos).
        if (remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }) {
            LinkRow(t("Ver a abertura da Poke (#1 apoiador)"), icon = Icons.Outlined.Movie) { pokeIntro = true }
            val st = dev.viko.listaanimes.ui.components.LocalSettings.current
            SwitchRow(t("Abertura da Poke"), st.introPoke) { v -> scope.launch { c.settings.setIntroPoke(v) } }
            SwitchRow(t("Ícone da Poke"), st.iconPoke) { v -> scope.launch { c.settings.setIconPoke(v) } }
            SwitchRow(t("Poke no carregamento"), st.loaderPoke) { v -> scope.launch { c.settings.setLoaderPoke(v) } }
        }
    }

    // Retrospectiva: ela se atualiza sozinha ao abrir; aqui ficam só os casos de teste.
    val year = java.time.LocalDate.now().year
    Group(t("Retrospectiva")) {
        LinkRow(t("Abrir a retrospectiva de {0}", year), icon = Icons.Outlined.CalendarMonth) { nav.recap(year) }
        LinkRow(t("Abrir a retrospectiva de {0}", year - 1), icon = Icons.Outlined.CalendarMonth) { nav.recap(year - 1) }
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
                    android.widget.Toast.makeText(ctx, t("Histórico apagado"), android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Group(t("Ovos de Páscoa")) {
        LinkRow(t("Perfil do Shinji Hirako (Sakanade)"), icon = Icons.Outlined.Egg) { nav.character(dev.viko.listaanimes.domain.Sakanade.HIRAKO) }
        LinkRow(t("Ver o 6 7"), sub = t("Nas obras com nota média 67%, toque 6 vezes na nota."), icon = Icons.Outlined.Egg) { sixSeven = true }
        LinkRow(t("Ver o ano novo"), sub = t("Aparece sozinho na primeira abertura de 1º a 7 de janeiro, ou na virada com o app aberto."), icon = Icons.Outlined.Celebration) { newYear = true }
        LinkRow(t("Obra com nota 67% (Tokyo Ghoul √A)"), icon = Icons.Outlined.Egg) { nav.detail(20850) }
    }

    Group(t("Atualizações")) {
        LinkRow(t("Ver o aviso do Bloqueador automático"), sub = t("Aparece sozinho em celulares Samsung com One UI 6 ou mais nova."), icon = Icons.Outlined.Shield) { blocker = true }
    }

    Group(t("Listas de curadoria")) {
        Text(
            curation?.let { cu -> t("{0} listas, {1} obras, {2} capas de listas personalizadas", cu.lists.size, cu.lists.sumOf { it.items.size }, cu.customListCovers.size) } ?: "-",
            style = Mono.style(12), color = p.textSecondary, modifier = Modifier.padding(16.dp),
        )
    }

    Group(t("Selos")) {
        LinkRow(t("Atualizar selos agora"), sub = t("Baixa o selos.json de novo, sem esperar a próxima hora.")) {
            scope.launch {
                c.selos.refreshIfStale(force = true)
                android.widget.Toast.makeText(ctx, t("Selos atualizados"), android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    Group(t("Informações")) {
        Text(info, style = Mono.style(12), color = p.textSecondary, modifier = Modifier.padding(16.dp))
        Text(
            t("Exclusivos: {0}", perks.joinToString { it.key }.ifEmpty { "-" }),
            style = Mono.style(12), color = p.textSecondary, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        )
    }

    Group(null) {
        LinkRow(t("Desligar as ferramentas de teste"), icon = Icons.Outlined.PowerSettingsNew) {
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
    if (shikaiIntro) Dialog(onDismissRequest = { shikaiIntro = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val st = dev.viko.listaanimes.ui.components.LocalSettings.current
        dev.viko.listaanimes.ui.components.ShikaiIntro(onDone = { shikaiIntro = false }, onFail = { shikaiIntro = false }, sound = st.introSound)
    }
    if (pokeIntro) Dialog(onDismissRequest = { pokeIntro = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        dev.viko.listaanimes.ui.components.PokeIntro(onDone = { pokeIntro = false }, controls = true)
    }
    intro?.let { full ->
        Dialog(onDismissRequest = { intro = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(Modifier.fillMaxSize().background(p.background)) { IntroOverlay(supporter = full, onDone = { intro = null }) }
        }
    }
}
