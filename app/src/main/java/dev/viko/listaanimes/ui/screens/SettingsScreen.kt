package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.ui.components.panel
import dev.viko.listaanimes.ui.components.Segmented
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.outlined.Search
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.offset
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.FilterAlt
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.pressable
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import dev.viko.listaanimes.ui.components.enterAnimation
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.viko.listaanimes.BuildConfig
import dev.viko.listaanimes.data.settings.ThemeMode
import kotlin.math.roundToInt
import dev.viko.listaanimes.data.sync.Notifier
import dev.viko.listaanimes.data.sync.WorkScheduler
import dev.viko.listaanimes.domain.TitleLanguage
import dev.viko.listaanimes.domain.score.ScoreSystem
import dev.viko.listaanimes.ui.components.LinkRow
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.MessageBar
import dev.viko.listaanimes.ui.components.Pill
import dev.viko.listaanimes.ui.components.ScoreSize
import dev.viko.listaanimes.ui.components.ScoreView
import dev.viko.listaanimes.ui.components.SectionHeader
import dev.viko.listaanimes.ui.components.ThinDivider
import dev.viko.listaanimes.ui.components.TopBar
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.nav.Nav
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Serviços comuns; os que aparecem nos detalhes abertos entram na lista também. */
private val commonServices = listOf(
    "Crunchyroll", "Netflix", "Amazon Prime Video", "Disney Plus", "HIDIVE", "Max", "Hulu", "YouTube",
    "Bilibili TV", "iQ", "Apple TV", "Globoplay", "MANGA Plus", "Webtoon", "K MANGA", "Comikey", "INKR",
)

@Composable
fun SettingsScreen(nav: Nav, section: String? = null) {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val p = AppTheme.palette
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val known by c.settings.knownServices.collectAsStateWithLifecycle(initialValue = emptySet())
    var message by remember { mutableStateOf<String?>(null) }
    var confirmLogout by remember { mutableStateOf(false) }
    // Ação de notificação esperando a permissão.
    var pendingNotif by remember { mutableStateOf<(suspend () -> Unit)?>(null) }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val action = pendingNotif
        pendingNotif = null
        if (granted && action != null) scope.launch { action() }
        if (!granted) message = t("Sem permissão de notificação.")
    }

    fun enableNotification(enable: Boolean, set: suspend (Boolean) -> Unit) {
        val anyOn = s.notifyEpisodes || s.notifyRelated || s.notifyDataChange || s.notifySocial
        if (enable && Build.VERSION.SDK_INT >= 33 && !Notifier.hasPermission(ctx)) {
            pendingNotif = { set(true); WorkScheduler.runAiringCheckNow(ctx) }
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        scope.launch {
            set(enable)
            if (enable && !anyOn) WorkScheduler.runAiringCheckNow(ctx)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            message = runCatching { c.backup.export(uri) }.fold({ t("Backup salvo.") }, { t("Não foi possível salvar o backup.") })
        }
    }
    var exporting by remember { mutableStateOf<String?>(null) }
    val zipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            exporting = t("Preparando…")
            message = runCatching { c.dataExport.export(uri) { exporting = it } }.fold(
                { r -> if (r.online) t("Exportação salva: {0} obras.", r.entries) else t("Exportação salva sem postagens: o AniList não respondeu.") },
                { t("Não foi possível salvar a exportação.") },
            )
            exporting = null
        }
    }
    fun runImport(uri: android.net.Uri) = scope.launch {
        message = runCatching { c.backup.import(uri) }.fold(
            { t("Backup restaurado: {0} notas especiais, {1} rascunhos.", it.specialScores.size, it.reviewDrafts.size) },
            { t("Arquivo inválido.") },
        )
    }
    var otherAccountBackup by remember { mutableStateOf<android.net.Uri?>(null) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val peek = runCatching { c.backup.peek(uri) }.getOrNull()
            when {
                peek == null -> message = t("Arquivo inválido.")
                dev.viko.listaanimes.data.backup.BackupFormat.isFromOtherAccount(peek, c.settings.viewerIdNow()) -> otherAccountBackup = uri
                else -> runImport(uri)
            }
        }
    }
    otherAccountBackup?.let { uri ->
        AlertDialog(
            onDismissRequest = { otherAccountBackup = null },
            title = { Text(t("Backup de outra conta")) },
            text = { Text(t("Este backup é de outra conta. Restaurar mesmo assim vai substituir as notas especiais e rascunhos desta conta.")) },
            confirmButton = { TextButton(onClick = { otherAccountBackup = null; runImport(uri) }) { Text(t("Restaurar")) } },
            dismissButton = { TextButton(onClick = { otherAccountBackup = null }) { Text(t("Cancelar")) } },
            shape = RoundedCornerShape(6.dp),
        )
    }

    val cat = SettingsCategory.entries.firstOrNull { it.route == section }
    Column(Modifier.fillMaxSize()) {
        TopBar(cat?.title ?: t("Configurações"), onBack = nav::back)
        message?.let { MessageBar(it, t("OK")) { message = null } }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            when (cat) {
                null -> {
                    // Categorias em grupos, cada uma com um resumo do que está escolhido.
                    var i = 0
                    SettingsCategory.groups(s.devTools).forEach { (title, cats) ->
                        Group(title) {
                            cats.forEach { k ->
                                CategoryRow(k, summary(k, s), Modifier.enterAnimation(i++)) {
                                    if (k == SettingsCategory.PROFILE) nav.customize() else nav.settings(k.route)
                                }
                            }
                        }
                    }
                }
                SettingsCategory.ACCOUNT -> AccountsSection(onMessage = { message = it }, onLogout = { confirmLogout = true })
                SettingsCategory.APPEARANCE -> {
                    val lookPerks by c.myPerks.collectAsStateWithLifecycle(initialValue = emptySet())
                    val pokeAssets = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                    Group(t("Temas")) {
                        LookPicker(
                            dev.viko.listaanimes.data.settings.Look.available(lookPerks, pokeAssets),
                            dev.viko.listaanimes.data.settings.Look.current(s),
                        ) { l -> scope.launch { c.settings.applyLook(l) } }
                    }
                    if (s.accent == dev.viko.listaanimes.data.settings.Accent.VYTRA && !s.materialYou) Group(t("Transparência e brilho do Vytra")) {
                        Options(dev.viko.listaanimes.data.settings.Glass.entries.map { it to it.label }, s.vytraGlass) { v -> scope.launch { c.settings.setVytraGlass(v) } }
                        if (s.theme == ThemeMode.OLED || s.theme == ThemeMode.OLED_PLUS || s.highContrast) Text(
                            t("No preto puro só o brilho muda. No alto contraste, nenhum dos dois aparece."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                    Group(null) {
                        dev.viko.listaanimes.ui.components.LinkRow(
                            t("Personalizar tudo"),
                            sub = t("Tema, cor de destaque, ícone, abertura e os detalhes de cada um."),
                        ) { nav.settings(SettingsCategory.CUSTOMIZE.route) }
                    }
                }
                SettingsCategory.CUSTOMIZE -> {
                    Group(t("Tema")) {
                        val themeSelos by c.myPerks.collectAsStateWithLifecycle(initialValue = emptySet())
                        ThemePicker(s.theme, s.accent, plus = dev.viko.listaanimes.domain.Selo.APOIADOR in themeSelos) { scope.launch { c.settings.setTheme(it) } }
                        if (Build.VERSION.SDK_INT >= 31) {
                            SwitchRow(t("Material You (cores do papel de parede)"), s.materialYou) { v -> scope.launch { c.settings.setMaterialYou(v) } }
                        }
                        if (s.theme == ThemeMode.OLED_PLUS && dev.viko.listaanimes.domain.Selo.APOIADOR in themeSelos)
                            SwitchRow(t("Vazar a cor no fundo"), s.plusBleed) { v -> scope.launch { c.settings.setPlusBleed(v) } }
                        SwitchRow(t("Página da obra na cor da capa"), s.detailTint) { v -> scope.launch { c.settings.setDetailTint(v) } }
                    }
                    if (s.accent == dev.viko.listaanimes.data.settings.Accent.VYTRA && !s.materialYou) Group(t("Transparência e brilho do Vytra")) {
                        Options(dev.viko.listaanimes.data.settings.Glass.entries.map { it to it.label }, s.vytraGlass) { v -> scope.launch { c.settings.setVytraGlass(v) } }
                        if (s.theme == ThemeMode.OLED || s.theme == ThemeMode.OLED_PLUS || s.highContrast) Text(
                            t("No preto puro só o brilho muda. No alto contraste, nenhum dos dois aparece."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                    Group(t("Cor de destaque")) {
                        if (s.materialYou && Build.VERSION.SDK_INT >= 31) {
                            Text(t("A cor vem do papel de parede."), style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(16.dp))
                        } else Box(Modifier.padding(vertical = 12.dp)) { AccentPicker(s.accent) { a -> scope.launch { c.settings.setAccent(a) } } }
                    }
                    Group(t("Abertura")) {
                        val pokeOk = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                        val introSelos by c.myPerks.collectAsStateWithLifecycle(initialValue = emptySet())
                        // Apoiadores escolhem entre a Mimi completa e só o contorno (antes era um switch à parte).
                        val fullOk = dev.viko.listaanimes.domain.Selo.APOIADOR in introSelos
                        val introNow = when {
                            s.introShikai -> "shikai"; s.introPoke && pokeOk -> "poke"
                            fullOk && !s.introFull -> "contorno"; else -> "padrao"
                        }
                        Options(
                            listOfNotNull(
                                "padrao" to (if (fullOk) t("Mimi completa") else t("Padrão")),
                                ("contorno" to t("Só o contorno da Mimi")).takeIf { fullOk },
                                ("poke" to t("Poke")).takeIf { pokeOk }, "shikai" to t("Shikai (Bleach)"),
                            ),
                            introNow,
                        ) { v ->
                            scope.launch {
                                when (v) {
                                    "shikai" -> c.settings.setIntroShikai(true)
                                    "poke" -> c.settings.setIntroPoke(true)
                                    else -> { c.settings.setIntroShikai(false); c.settings.setIntroPoke(false); if (fullOk) c.settings.setIntroFull(v == "padrao") }
                                }
                            }
                        }
                        if (s.introShikai) SwitchRow(t("Som na abertura"), s.introSound, sub = t("Segue o volume de mídia; não toca no silencioso nem durante ligações.")) { v -> scope.launch { c.settings.setIntroSound(v) } }
                    }
                    Group(t("Carregamento")) {
                        val pokeOk = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                        val loaderNow = when { s.loaderPernida -> "pernida"; s.loaderPoke && pokeOk -> "poke"; else -> "gata" }
                        Options(
                            listOfNotNull("gata" to t("Gatinha"), ("poke" to t("Poke")).takeIf { pokeOk }, "pernida" to t("Pernida (Bleach)")),
                            loaderNow,
                        ) { v ->
                            scope.launch {
                                when (v) {
                                    "pernida" -> c.settings.setLoaderPernida(true)
                                    "poke" -> c.settings.setLoaderPoke(true)
                                    else -> { c.settings.setLoaderPernida(false); c.settings.setLoaderPoke(false) }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
                            dev.viko.listaanimes.ui.components.CatLoader(size = 48.dp)
                        }
                    }
                    Group(t("Mascote")) {
                        val pokeOk = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                        val mascotNow = when { !s.mimiEggs -> "nenhum"; s.mascotPoke && pokeOk -> "poke"; else -> "mimi" }
                        Options(
                            listOfNotNull("mimi" to t("Mimi"), ("poke" to t("Poke")).takeIf { pokeOk }, "nenhum" to t("Nenhum")),
                            mascotNow,
                        ) { v ->
                            scope.launch {
                                c.settings.setMimiEggs(v != "nenhum")
                                if (pokeOk) c.settings.setMascotPoke(v == "poke")
                            }
                        }
                        Text(
                            t("Às vezes ela aparece em telas vazias, no seu perfil e no Sobre. Toque nela e ela foge."),
                            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                    Group(t("Ícone do app")) {
                        val mySelos by c.myPerks.collectAsStateWithLifecycle(initialValue = emptySet())
                        val supporter = dev.viko.listaanimes.domain.Selo.APOIADOR in mySelos
                        val pokeOk = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                        val cclOk = dev.viko.listaanimes.domain.Selo.EARLY_ADOPTER in mySelos
                        val colored = s.iconColored && supporter
                        // Mesma prioridade do MainActivity.onStop: Poke > CCL > Orihime > Mimi > cor.
                        val kind = when {
                            s.iconPoke && pokeOk -> IconKind.POKE
                            s.iconCcl && cclOk -> IconKind.CCL
                            s.iconOrihime -> IconKind.ORIHIME
                            dev.viko.listaanimes.domain.IconRules.useMimi(s.iconMimi, pickedColor = s.iconAccent != null) -> IconKind.MIMI
                            else -> IconKind.COLOR
                        }
                        Box(Modifier.padding(vertical = 12.dp)) {
                            IconPicker(
                                kind, s.iconAccent, s.accent, s.iconDark, colored,
                                orihimeAccent = if (s.orihimeFollow) s.accent else dev.viko.listaanimes.data.settings.Accent.BLEACH,
                                approximate = s.orihimeFollow && s.materialYou && Build.VERSION.SDK_INT >= 31,
                                pokeOk = pokeOk, cclOk = cclOk,
                                onMimi = { scope.launch { c.settings.setIconMimi() } },
                                onOrihime = { scope.launch { c.settings.setIconOrihime() } },
                                onPoke = { scope.launch { c.settings.setIconPoke(true) } },
                                onCcl = { scope.launch { c.settings.setIconCcl(true) } },
                            ) { a -> scope.launch { c.settings.setIconAccent(a) } }
                        }
                        // Os ajustes de cada ícone aparecem só quando valem para o escolhido.
                        if (kind == IconKind.ORIHIME) ChoiceRow(t("Fundo da Orihime"), listOf(t("Lavanda"), t("Cor do app")), if (s.orihimeFollow) 1 else 0) { i ->
                            scope.launch { c.settings.setOrihimeFollow(i == 1) }
                        }
                        if ((kind == IconKind.MIMI || kind == IconKind.COLOR) && supporter) ChoiceRow(t("Mimi"), listOf(t("Contorno"), t("Colorida")), if (s.iconColored) 1 else 0) { i ->
                            scope.launch { c.settings.setIconColored(i == 1) }
                        }
                        if (kind == IconKind.COLOR || (kind == IconKind.ORIHIME && s.orihimeFollow)) ChoiceRow(t("Fundo"), listOf(t("Claro"), t("Escuro")), if (s.iconDark) 1 else 0) { i ->
                            scope.launch { c.settings.setIconDark(i == 1) }
                        }
                        Text(
                            t("O ícone muda quando você sai do app. Se o atalho sumir da tela inicial, o app oferece colocar de novo."),
                            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }
                SettingsCategory.LISTS -> {
                    Group(t("Exibição")) {
                        SwitchRow(t("Mostrar listas em grade"), s.gridLayout) { v -> scope.launch { c.settings.setGridLayout(v) } }
                        SwitchRow(t("Dar nota direto na grade"), s.gridScore) { v -> scope.launch { c.settings.setGridScore(v) } }
                        SwitchRow(t("Pedir nota ao marcar como completo"), s.askScoreOnComplete) { v -> scope.launch { c.settings.setAskScoreOnComplete(v) } }
                    }
                    Group(t("Ordem das categorias")) {
                        StatusOrderEditor(
                            s.statusOrder, s.homeHidden,
                            onOrder = { v -> scope.launch { c.settings.setStatusOrder(v) } },
                            onHidden = { v -> scope.launch { c.settings.setHomeHidden(v) } },
                            onReset = { scope.launch { c.settings.resetStatusOrder() } },
                        )
                    }
                    Group(t("Idioma dos títulos")) {
                        Options(TitleLanguage.entries.map { it to it.label }, s.titleLanguage) { scope.launch { c.settings.setTitleLanguage(it, fromAccount = false) } }
                    }
                }
                SettingsCategory.LANGUAGE -> {
                    Group(null) {
                        val chosenLang = remember { dev.viko.listaanimes.i18n.I18n.chosen(ctx) }
                        Options(
                            dev.viko.listaanimes.i18n.AppLanguage.entries.map { it to (if (it == dev.viko.listaanimes.i18n.AppLanguage.SYSTEM) t("Sistema") else it.nativeName) },
                            chosenLang,
                        ) { l ->
                            if (l != chosenLang) {
                                dev.viko.listaanimes.i18n.I18n.save(ctx, l)
                                // Reabre o app no novo idioma.
                                ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let { i ->
                                    ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
                                }
                                Runtime.getRuntime().exit(0)
                            }
                        }
                    }
                }
                SettingsCategory.CONTENT -> ContentSection()
                SettingsCategory.ACCESSIBILITY -> AccessibilitySection(s)
                SettingsCategory.SCORES -> {
                    // Prévia no topo: como suas notas aparecem agora (principal + secundário).
                    ScorePreviewHero(s.primaryScore, s.secondaryScore)
                    Group(t("Sistema de nota principal")) {
                        ScoreSystemGrid(ScoreSystem.entries.toList(), s.primaryScore) { it?.let { v -> scope.launch { c.settings.setPrimaryScore(v) } } }
                    }
                    Group(t("Sistema de nota secundário")) {
                        ScoreSystemGrid(listOf<ScoreSystem?>(null) + ScoreSystem.entries, s.secondaryScore) { scope.launch { c.settings.setSecondaryScore(it) } }
                    }
                }
                SettingsCategory.SOCIAL -> {
                    Group(t("Links do AniList")) {
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        Column(Modifier.fillMaxWidth().clickable { openLinkSettings(ctx) }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                            Text(t("Abrir links do AniList no app"), style = MaterialTheme.typography.bodyLarge)
                            Text(t("No Android, ative \"Abrir links compatíveis\" e marque anilist.co."), style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary)
                        }
                    }
                    Group(t("Fórum")) {
                        SwitchRow(t("Separar o fórum por categoria"), s.forumByCategory) { v -> scope.launch { c.settings.setForumByCategory(v) } }
                    }
                    Group(t("Spoilers")) {
                        SwitchRow(t("Proteção de spoiler"), s.spoilerGuard) { v -> scope.launch { c.settings.setSpoilerGuard(v) } }
                        Text(
                            t("Anotações de quem já passou do seu episódio e reviews de obras que você ainda não terminou vêm borradas. Tocar revela."),
                            style = MaterialTheme.typography.bodySmall, color = AppTheme.palette.textSecondary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                }
                SettingsCategory.STREAMING -> {
                    Group(null) {
                        StreamingServicesPicker((commonServices + known).distinct(), s.myServices) { sv ->
                            scope.launch { c.settings.setMyServices(if (sv in s.myServices) s.myServices - sv else s.myServices + sv) }
                        }
                    }
                    Group(t("Conectores personalizados")) { ConnectorsSection() }
                }
                SettingsCategory.NOTIFICATIONS -> {
                    Group(null) {
                        SwitchRow(t("Episódio novo de anime que estou vendo"), s.notifyEpisodes) { enableNotification(it) { v -> c.settings.setNotifyEpisodes(v) } }
                        SwitchRow(t("Obra relacionada adicionada"), s.notifyRelated) { enableNotification(it) { v -> c.settings.setNotifyRelated(v) } }
                        SwitchRow(t("Mudança em obra da lista"), s.notifyDataChange) { enableNotification(it) { v -> c.settings.setNotifyDataChange(v) } }
                        SwitchRow(t("Social (curtidas, respostas, seguidores, menções)"), s.notifySocial) { enableNotification(it) { v -> c.settings.setNotifySocial(v) } }
                        SwitchRow(t("Alguém que sigo terminou uma obra da minha lista"), s.notifyFriendsDone) { enableNotification(it) { v -> c.settings.setNotifyFriendsDone(v) } }
                    }
                }
                SettingsCategory.BACKUP -> {
                    Group(null) {
                        Text(
                            t("Notas especiais, rascunhos e configurações. A lista fica no AniList."),
                            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(16.dp),
                        )
                        LinkRow(t("Exportar"), icon = androidx.compose.material.icons.Icons.Outlined.Upload) { exportLauncher.launch("listonatha-backup-${LocalDate.now()}.json") }
                        LinkRow(t("Importar"), icon = androidx.compose.material.icons.Icons.Outlined.Download) { importLauncher.launch(arrayOf("application/json", "application/zip", "text/plain", "*/*")) }
                    }
                    Group(t("Todos os seus dados")) {
                        Text(
                            t("Um .zip com planilhas da lista, diário, reviews, favoritos e postagens, mais o backup do app. Abre no Excel e no Google Planilhas."),
                            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(16.dp),
                        )
                        LinkRow(exporting ?: t("Exportar tudo (.zip)"), icon = androidx.compose.material.icons.Icons.Outlined.FolderZip) {
                            if (exporting == null) scope.launch { zipLauncher.launch(c.dataExport.fileName()) }
                        }
                    }
                }
                SettingsCategory.ABOUT -> AboutSection()
                SettingsCategory.DEBUG -> DebugSection(nav)
                SettingsCategory.PROFILE -> {}
            }
        }
    }

    val unsent by c.db.pending().observeCount().collectAsStateWithLifecycle(initialValue = 0)
    if (confirmLogout) AlertDialog(
        onDismissRequest = { confirmLogout = false },
        title = { Text(t("Sair da conta?")) },
        text = {
            Text(
                if (unsent > 0) t("Há alterações não enviadas ao AniList. Sair mesmo assim? Elas ficam guardadas e são enviadas quando você entrar de novo nesta conta.")
                else t("As notas especiais e os rascunhos desta conta ficam guardados no aparelho e voltam quando você entrar de novo."),
            )
        },
        confirmButton = { TextButton(onClick = { confirmLogout = false; c.auth.logout() }) { Text(t("Sair")) } },
        dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text(t("Cancelar")) } },
        shape = RoundedCornerShape(6.dp),
    )
}

/** Escolha única em lista: o texto e uma marca na opção escolhida (sem pílulas). */
@Composable
private fun <T> Options(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    val p = AppTheme.palette
    options.forEach { (v, label) ->
        Row(
            Modifier.fillMaxWidth().clickable { onSelect(v) }.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), color = if (v == selected) p.text else p.textSecondary)
            if (v == selected) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Check, null, tint = p.accent, modifier = Modifier.size(20.dp))
        }
    }
}

/** Tema em miniaturas lado a lado: o fundo, duas linhas de texto e a cor de destaque de cada um. */
@Composable
private fun ThemePicker(selected: ThemeMode, accent: dev.viko.listaanimes.data.settings.Accent, plus: Boolean, onSelect: (ThemeMode) -> Unit) {
    val p = AppTheme.palette
    data class Look(val bg: Long, val line: Long, val dark: Boolean)
    fun look(m: ThemeMode) = when (m) {
        ThemeMode.LIGHT -> Look(0xFFF6F4EF, 0xFF1F1D1A, false)
        ThemeMode.DARK -> Look(0xFF161616, 0xFFECE8E1, true)
        ThemeMode.OLED -> Look(0xFF000000, 0xFFECE8E1, true)
        ThemeMode.OLED_PLUS -> Look(0xFF000000, accent.dark, true)
        ThemeMode.SYSTEM -> Look(0xFF161616, 0xFFECE8E1, true)
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        // OLED+ só aparece para apoiadores.
        ThemeMode.entries.filter { it != ThemeMode.OLED_PLUS || plus }.forEach { m ->
            val l = look(m); val sel = m == selected
            Column(Modifier.weight(1f).clickable { onSelect(m) }, horizontalAlignment = Alignment.CenterHorizontally) {
                val shape = RoundedCornerShape(8.dp)
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().height(72.dp).clip(shape)
                        .border(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.divider, shape),
                ) {
                    // "Sistema": metade clara, metade escura.
                    if (m == ThemeMode.SYSTEM) Row(Modifier.fillMaxSize()) {
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFFF6F4EF)))
                        androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxSize().background(androidx.compose.ui.graphics.Color(0xFF161616)))
                    } else androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color(l.bg)))
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        val lineColor = androidx.compose.ui.graphics.Color(if (m == ThemeMode.SYSTEM) 0xFF8A857D else l.line)
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.8f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(lineColor))
                        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth(0.5f).height(5.dp).clip(RoundedCornerShape(2.dp)).background(lineColor.copy(alpha = 0.5f)))
                        androidx.compose.foundation.layout.Box(Modifier.size(12.dp).clip(androidx.compose.foundation.shape.CircleShape).background(androidx.compose.ui.graphics.Color(if (l.dark) accent.dark else accent.light)))
                    }
                }
                Text(m.label, style = MaterialTheme.typography.labelMedium, color = if (sel) p.text else p.textSecondary, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/**
 * Temas prontos em miniatura: cada cartão é a lista do app desenhada nas cores do tema
 * (fundo, capas, linhas de progresso), com o mascote no canto quando o tema tem um.
 */
@Composable
private fun LookPicker(looks: List<dev.viko.listaanimes.data.settings.Look>, current: dev.viko.listaanimes.data.settings.Look?, onPick: (dev.viko.listaanimes.data.settings.Look) -> Unit) {
    val p = AppTheme.palette
    val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        // Linhas de 2 montadas à mão: na FlowRow com peso o nome embaixo da miniatura era cortado.
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            looks.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { l -> LookCard(l, l == current, sysDark, Modifier.weight(1f)) { onPick(l) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (current == null) Text(
            t("Personalizado: você mexeu em algo depois de escolher um tema."),
            style = MaterialTheme.typography.bodySmall, color = p.textSecondary, modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
private fun LookCard(l: dev.viko.listaanimes.data.settings.Look, sel: Boolean, sysDark: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = AppTheme.palette
    val dark = when (l.theme) { ThemeMode.LIGHT -> false; ThemeMode.SYSTEM -> sysDark; else -> true }
    val bg = if (l == dev.viko.listaanimes.data.settings.Look.VYTRA) androidx.compose.ui.graphics.Color(0xFF10141C) else when (l.theme) { ThemeMode.LIGHT -> androidx.compose.ui.graphics.Color(0xFFF6F4EF); ThemeMode.DARK -> androidx.compose.ui.graphics.Color(0xFF161616); ThemeMode.SYSTEM -> if (sysDark) androidx.compose.ui.graphics.Color(0xFF161616) else androidx.compose.ui.graphics.Color(0xFFF6F4EF); else -> androidx.compose.ui.graphics.Color.Black }
    val accent = androidx.compose.ui.graphics.Color(if (dark) l.accent.dark else l.accent.light)
    val ink = if (l.theme == ThemeMode.OLED_PLUS) androidx.compose.ui.graphics.lerp(androidx.compose.ui.graphics.Color(0xFFECE8E1), accent, 0.35f) else if (dark) androidx.compose.ui.graphics.Color(0xFFECE8E1) else androidx.compose.ui.graphics.Color(0xFF1F1D1A)
    val card = if (l.theme == ThemeMode.OLED_PLUS) accent.copy(alpha = 0.16f) else ink.copy(alpha = 0.07f)
    val shape = RoundedCornerShape(8.dp)
    Column(modifier.clip(shape).clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().height(130.dp).clip(shape).background(bg)
                .border(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.divider, shape),
        ) {
            Column(Modifier.padding(8.dp).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0.75f, 0.4f, 0.9f).forEach { prog ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(card).padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.width(10.dp).height(14.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = 0.55f)))
                        Spacer(Modifier.width(5.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(Modifier.fillMaxWidth(0.8f).height(3.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.8f)))
                            Box(Modifier.fillMaxWidth().height(2.dp).clip(RoundedCornerShape(1.dp)).background(ink.copy(alpha = 0.15f))) {
                                Box(Modifier.fillMaxWidth(prog).fillMaxSize().background(accent))
                            }
                        }
                    }
                }
            }
            val mascot = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(30.dp)
            when {
                l.poke -> dev.viko.listaanimes.ui.components.CatLoader(mascot, size = 30.dp, blink = true, poke = true)
                // O Ichigo (primeira pose da abertura) em pé no canto, em pixel art.
                l.bleach -> dev.viko.listaanimes.ui.components.IchigoSprite(Modifier.align(Alignment.BottomEnd).padding(2.dp).size(50.dp))
                // A Mimi sentada no canto (PNG/WebP: o ícone em <inset> derruba o painterResource).
                l.mimiIcon -> androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.mimi_sitting), null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).height(40.dp),
                )
            }
            if (sel) Box(
                Modifier.align(Alignment.TopEnd).padding(5.dp).size(18.dp).clip(androidx.compose.foundation.shape.CircleShape).background(p.accent),
                contentAlignment = Alignment.Center,
            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Check, null, tint = p.background, modifier = Modifier.size(12.dp)) }
        }
        Column(Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp)) {
            Text(l.label, style = MaterialTheme.typography.titleSmall, color = if (sel) p.accent else p.text, maxLines = 1)
            Text(l.description, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 2, minLines = 2)
        }
    }
}

/** Tela do Android onde o usuário deixa o app abrir links anilist.co. */
private fun openLinkSettings(ctx: android.content.Context) {
    val uri = android.net.Uri.parse("package:" + ctx.packageName)
    val details = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
    val byDefault = if (android.os.Build.VERSION.SDK_INT >= 31) android.content.Intent(android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, uri) else null
    // Alguns sistemas (ex.: MIUI) não têm a tela de links; cai na tela do app.
    listOfNotNull(byDefault, details).firstOrNull { i ->
        runCatching { ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}

@Composable
internal fun SwitchRow(text: String, checked: Boolean, sub: String? = null, onChange: (Boolean) -> Unit) {
    val p = AppTheme.palette
    // A linha inteira liga e desliga, não só o switch.
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.background, uncheckedBorderColor = p.divider, uncheckedTrackColor = p.background, uncheckedThumbColor = p.textTertiary))
    }
}

/**
 * Grupo de opções: título pequeno em cinza e as linhas direto no fundo, como nas configurações do Android.
 * Sem cartão nem cor no título (o visual de "blocos arredondados" parecia genérico).
 */
@Composable
fun Group(title: String?, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val p = AppTheme.palette
    if (title != null) Text(
        title, style = MaterialTheme.typography.labelMedium, color = p.textTertiary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp),
    ) else Spacer(Modifier.height(12.dp))
    Column(Modifier.fillMaxWidth(), content = content)
}


/** Bolinhas com as cores de destaque; a escolhida ganha um anel. */
/**
 * Cor de destaque como uma cartela de tinta: uma faixa contínua, cada cor um pedaço; a escolhida ganha um ✓
 * e o nome aparece uma vez embaixo (no lugar de bolinhas com nome embaixo de cada uma).
 */
@Composable
private fun AccentPicker(selected: dev.viko.listaanimes.data.settings.Accent, onPick: (dev.viko.listaanimes.data.settings.Accent) -> Unit) {
    val dark = AppTheme.palette.background.luminance() < 0.5f
    val p = AppTheme.palette
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(8.dp))) {
            dev.viko.listaanimes.data.settings.Accent.byTone.forEach { a ->
                val color = androidx.compose.ui.graphics.Color(if (dark) a.dark else a.light)
                val sel = a == selected
                val grow by androidx.compose.animation.core.animateFloatAsState(if (sel) 1.6f else 1f, label = "grow")
                androidx.compose.foundation.layout.Box(
                    Modifier.weight(grow).fillMaxSize().background(color).clickable { onPick(a) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (sel) androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Filled.Check, a.label,
                        tint = if (color.luminance() > 0.55f) androidx.compose.ui.graphics.Color(0xFF111111) else androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(selected.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                "#%06X".format((if (dark) selected.dark else selected.light) and 0xFFFFFF),
                style = dev.viko.listaanimes.ui.theme.Mono.style(12), color = p.textTertiary,
            )
        }
    }
}


enum class SettingsCategory(
    val route: String,
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
) {
    ACCOUNT("conta", t("Contas"), androidx.compose.material.icons.Icons.Outlined.AccountCircle),
    PROFILE("perfil", t("Personalizar perfil"), androidx.compose.material.icons.Icons.Outlined.Brush),
    APPEARANCE("aparencia", t("Aparência"), androidx.compose.material.icons.Icons.Outlined.Palette),
    /** Fora da lista principal: aberta por "Personalizar tudo" na Aparência. */
    CUSTOMIZE("personalizar", t("Personalizar aparência"), androidx.compose.material.icons.Icons.Outlined.Palette),
    LANGUAGE("idioma", t("Idioma"), androidx.compose.material.icons.Icons.Outlined.Language),
    LISTS("listas", t("Listas e títulos"), androidx.compose.material.icons.Icons.AutoMirrored.Outlined.ViewList),
    CONTENT("conteudo", t("Conteúdo e filtros"), androidx.compose.material.icons.Icons.Outlined.FilterAlt),
    SCORES("notas", t("Sistemas de nota"), androidx.compose.material.icons.Icons.Outlined.StarOutline),
    ACCESSIBILITY("acessibilidade", t("Acessibilidade"), androidx.compose.material.icons.Icons.Outlined.Accessibility),
    SOCIAL("social", t("Social e fórum"), androidx.compose.material.icons.Icons.Outlined.Forum),
    STREAMING("streaming", t("Meus serviços de streaming"), androidx.compose.material.icons.Icons.Outlined.LiveTv),
    NOTIFICATIONS("notificacoes", t("Notificações"), androidx.compose.material.icons.Icons.Outlined.Notifications),
    BACKUP("backup", t("Backup"), androidx.compose.material.icons.Icons.Outlined.CloudSync),
    ABOUT("sobre", t("Sobre"), androidx.compose.material.icons.Icons.Outlined.Info),
    DEBUG("debug", t("Ferramentas de teste"), androidx.compose.material.icons.Icons.Outlined.BugReport);

    companion object {
        /** [devTools]: as ferramentas de teste só aparecem depois dos 7 toques na versão. */
        fun groups(devTools: Boolean = false): List<Pair<String, List<SettingsCategory>>> = listOf(
            t("Conta") to listOf(ACCOUNT, PROFILE),
            t("Geral") to listOf(APPEARANCE, ACCESSIBILITY, LANGUAGE, LISTS, CONTENT, SCORES),
            t("Social e integrações") to listOf(SOCIAL, STREAMING, NOTIFICATIONS, BACKUP),
            t("App") to listOfNotNull(ABOUT, DEBUG.takeIf { devTools }),
        )
    }
}

private fun summary(k: SettingsCategory, s: dev.viko.listaanimes.data.settings.Settings): String = when (k) {
    SettingsCategory.ACCOUNT -> t("Trocar, adicionar ou sair")
    SettingsCategory.PROFILE -> t("Cor, banner e fundo animado")
    SettingsCategory.APPEARANCE -> listOf(s.theme.label, if (s.materialYou) t("Material You") else s.accent.label).joinToString(" · ")
    SettingsCategory.LANGUAGE -> dev.viko.listaanimes.i18n.I18n.lang.nativeName
    SettingsCategory.LISTS -> listOf(if (s.gridLayout) t("Grade") else t("Lista"), s.titleLanguage.label).joinToString(" · ")
    SettingsCategory.CONTENT -> listOfNotNull(
        if (s.showAdult) t("18+ visível") else t("18+ oculto"),
        (s.blockedGenres.size + s.blockedTags.size).takeIf { it > 0 }?.let { t("{0} bloqueados", it) },
    ).joinToString(" · ")
    SettingsCategory.SCORES -> listOfNotNull(s.primaryScore.label, s.secondaryScore?.label).joinToString(" · ")
    SettingsCategory.ACCESSIBILITY -> listOfNotNull(
        t("Texto {0}%", (s.textScale * 100).roundToInt()).takeIf { s.textScale != 1f },
        t("Menos movimento").takeIf { s.reduceMotion }, t("Alto contraste").takeIf { s.highContrast },
        t("Cores para daltonismo").takeIf { s.colorblind }, t("Negrito").takeIf { s.boldText },
    ).joinToString(" · ").ifEmpty { t("Texto, movimento, contraste e cores") }
    SettingsCategory.SOCIAL -> if (s.forumByCategory) t("Fórum por categoria") else t("Fórum em lista única")
    SettingsCategory.STREAMING -> if (s.myServices.isEmpty()) t("Nenhum marcado") else s.myServices.sorted().take(3).joinToString(", ") + if (s.myServices.size > 3) "…" else ""
    SettingsCategory.NOTIFICATIONS -> listOf(s.notifyEpisodes, s.notifyRelated, s.notifyDataChange, s.notifySocial, s.notifyFriendsDone).count { it }.let { if (it == 0) t("Desligadas") else t("{0} de {1} ligadas", it, 5) }
    SettingsCategory.BACKUP -> t("Exportar e importar")
    SettingsCategory.ABOUT -> t("Versão {0}", BuildConfig.VERSION_NAME)
    SettingsCategory.DEBUG -> t("Notificações, abertura e informações")
    SettingsCategory.CUSTOMIZE -> ""
}

@Composable
private fun CategoryRow(k: SettingsCategory, summary: String, modifier: Modifier, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Ícone simples, numa cor só (sem quadradinhos coloridos).
        androidx.compose.foundation.layout.Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(k.icon, null, tint = p.textSecondary, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(k.title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium))
            Text(summary, style = MaterialTheme.typography.bodySmall, color = p.textSecondary, maxLines = 1)
        }
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = p.textTertiary)
    }
}

private enum class IconKind { MIMI, ORIHIME, POKE, CCL, COLOR }

/** Linha com o nome à esquerda e um seletor segmentado à direita (no lugar de um switch). */
@Composable
private fun ChoiceRow(text: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        dev.viko.listaanimes.ui.components.Segmented(options, selected, onSelect)
    }
}

/** Escolha do ícone: Mimi, Orihime, Poke, CCL (quem tem) ou uma cor; o escolhido ganha o anel. */
@Composable
private fun IconPicker(
    kind: IconKind, selected: dev.viko.listaanimes.data.settings.Accent?, accent: dev.viko.listaanimes.data.settings.Accent, dark: Boolean, colored: Boolean,
    orihimeAccent: dev.viko.listaanimes.data.settings.Accent, approximate: Boolean, pokeOk: Boolean, cclOk: Boolean,
    onMimi: () -> Unit, onOrihime: () -> Unit, onPoke: () -> Unit, onCcl: () -> Unit,
    onPick: (dev.viko.listaanimes.data.settings.Accent?) -> Unit,
) {
    val p = AppTheme.palette
    @Composable
    fun Tile(label: String, sel: Boolean, onClick: () -> Unit, tile: @Composable () -> Unit) {
        Column(Modifier.width(64.dp).pressable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
            tile()
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (sel) p.accent else p.textSecondary, maxLines = 1)
        }
    }
    androidx.compose.foundation.layout.FlowRow(
        Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Tile("Mimi", kind == IconKind.MIMI, onMimi) {
            MimiTile(androidx.compose.ui.graphics.Color(0xFF4B1D96), androidx.compose.ui.graphics.Color(0xFF2C1060), kind == IconKind.MIMI, outline = !colored)
        }
        Tile(if (approximate) "Orihime ≈" else "Orihime", kind == IconKind.ORIHIME, onOrihime) { OrihimeTile(orihimeAccent, dark, kind == IconKind.ORIHIME) }
        if (pokeOk) Tile("Poke", kind == IconKind.POKE, onPoke) { LauncherTile("ic_launcher_poke", kind == IconKind.POKE) }
        if (cclOk) Tile("CCL", kind == IconKind.CCL, onCcl) { LauncherTile("ic_launcher_ccl", kind == IconKind.CCL) }
        // Lavanda (Bleach) não tem ícone de contorno próprio: usa o do branco.
        val options = listOf<dev.viko.listaanimes.data.settings.Accent?>(null) + dev.viko.listaanimes.data.settings.Accent.byTone.filter { it.iconBase == it }
        options.forEach { a ->
            val sel = kind == IconKind.COLOR && a == selected
            Tile(a?.label ?: t("Destaque"), sel, { onPick(a) }) { MiniIcon(a ?: accent, dark, colored, sel) }
        }
    }
}

/** Prévia de um ícone adaptativo do lançador (mipmap [name]), recortada como os outros. */
@Composable
private fun LauncherTile(name: String, selected: Boolean) {
    val p = AppTheme.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val img: androidx.compose.ui.graphics.ImageBitmap? = remember(name) {
        val id = ctx.resources.getIdentifier(name, "mipmap", ctx.packageName)
        if (id == 0) null else runCatching {
            val d = androidx.core.content.ContextCompat.getDrawable(ctx, id)!!
            val px = with(density) { 52.dp.roundToPx() }
            val bmp = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, px, px); d.draw(android.graphics.Canvas(bmp))
            bmp.asImageBitmap()
        }.getOrNull()
    }
    val ring by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(Modifier.size(52.dp).clip(shape).background(p.surfaceAlt).border(ring, p.accent, shape), contentAlignment = Alignment.Center) {
        if (img != null) androidx.compose.foundation.Image(img, null, Modifier.fillMaxSize())
    }
}

/**
 * Prévia do ícone da Orihime: o mesmo recurso do lançador (fundo da cor + retrato), na cor de destaque.
 * Com Material You, o lançador usa a cor do app mais próxima (o "≈" no nome avisa).
 */
@Composable
private fun OrihimeTile(accent: dev.viko.listaanimes.data.settings.Accent, dark: Boolean, selected: Boolean) {
    val p = AppTheme.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val name = dev.viko.listaanimes.domain.IconRules.orihimeAlias(accent.name.lowercase(), dark).removePrefix(".Icon_")
    val fg = dev.viko.listaanimes.R.drawable.ic_orihime_fg
    val bg = remember(name) { ctx.resources.getIdentifier("ic_${name}_bg", "color", ctx.packageName) }
    val ring by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(
        Modifier.size(52.dp).clip(shape)
            .background(if (bg != 0) androidx.compose.ui.res.colorResource(bg) else p.surfaceAlt)
            .border(ring, p.accent, shape),
        contentAlignment = Alignment.Center,
    ) {
        // A arte do ícone adaptativo ocupa a área de 108 dp; o centro (72 dp) é o que aparece.
        if (fg != 0) androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(fg), null,
            Modifier.requiredSize(78.dp), contentScale = androidx.compose.ui.layout.ContentScale.Fit,
        )
    }
}

/** Prévia do ícone: a Mimi no fundo da cor (o mesmo cálculo de res/drawable/ic_launcher_bg_mimi_*). */
@Composable
private fun MiniIcon(a: dev.viko.listaanimes.data.settings.Accent, dark: Boolean, colored: Boolean, selected: Boolean) {
    if (colored) { val (start, end) = mimiIconBg(a, dark); MimiTile(start, end, selected); return }
    // Ícone de todos: fundo neutro e o contorno da Mimi na cor (res/mipmap-anydpi-v26/ic_launcher_<cor>_<l|d>).
    val p = AppTheme.palette
    val bg = androidx.compose.ui.graphics.Color(if (dark) 0xFF1B1A18 else 0xFFF6F4EF)
    val line = androidx.compose.ui.graphics.Color(if (dark) a.dark else a.light)
    val ring by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(Modifier.size(52.dp).clip(shape).background(bg).border(ring, p.accent, shape), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.mimi_icon_head_outline), null, Modifier.size(36.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(line),
        )
    }
}

private fun mimiIconBg(a: dev.viko.listaanimes.data.settings.Accent, dark: Boolean): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> {
    fun mix(c: Long, to: Float, t: Float): androidx.compose.ui.graphics.Color {
        val ch = { shift: Int -> ((c shr shift) and 0xFF).toFloat() / 255f }
        val m = { v: Float -> v * (1 - t) + to * t }
        return androidx.compose.ui.graphics.Color(m(ch(16)), m(ch(8)), m(ch(0)))
    }
    return if (dark) mix(a.light, 0f, 0.25f) to mix(a.light, 0f, 0.62f) else mix(a.dark, 1f, 0.72f) to mix(a.dark, 1f, 0.40f)
}

@Composable
private fun MimiTile(start: androidx.compose.ui.graphics.Color, end: androidx.compose.ui.graphics.Color, selected: Boolean, outline: Boolean = false) {
    val p = AppTheme.palette
    val ring by androidx.compose.animation.core.animateDpAsState(if (selected) 3.dp else 0.dp, label = "ring")
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    Box(
        Modifier.size(52.dp).clip(shape)
            .background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(start, end)))
            .border(ring, p.accent, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (outline) androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.mimi_icon_head_outline), null, Modifier.size(36.dp),
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(androidx.compose.ui.graphics.Color(0xFFFFF4E6)),
        ) else androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(dev.viko.listaanimes.R.drawable.mimi_icon_head), null, Modifier.size(36.dp))
    }
}

/**
 * Ordem das categorias (status): vale para o Início e para a lista completa.
 * As setas mudam a posição; o switch diz se a categoria vira aba no Início (pelo menos uma fica).
 */
@Composable
private fun StatusOrderEditor(
    order: List<dev.viko.listaanimes.domain.ListStatus>,
    hidden: Set<dev.viko.listaanimes.domain.ListStatus>,
    onOrder: (List<dev.viko.listaanimes.domain.ListStatus>) -> Unit,
    onHidden: (Set<dev.viko.listaanimes.domain.ListStatus>) -> Unit,
    onReset: () -> Unit,
) {
    val p = AppTheme.palette
    val shownOnHome = order.count { it !in hidden }
    Text(
        t("Vale para o Início e a lista completa. O switch mostra a categoria como aba no Início."),
        style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    )
    order.forEachIndexed { index, st ->
        val onHome = st !in hidden
        val col = dev.viko.listaanimes.ui.theme.statusColor(st)
        val anime = st.label(dev.viko.listaanimes.domain.MediaKind.ANIME)
        val manga = st.label(dev.viko.listaanimes.domain.MediaKind.MANGA)
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${index + 1}", style = dev.viko.listaanimes.ui.theme.Mono.style(12), color = p.textTertiary, modifier = Modifier.width(18.dp))
            dev.viko.listaanimes.ui.components.StatusIcon(st, dev.viko.listaanimes.domain.MediaKind.ANIME, col, 20.dp)
            Spacer(Modifier.width(10.dp))
            Text(if (anime == manga) anime else "$anime / $manga", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            androidx.compose.material3.IconButton(
                onClick = { onOrder(order.toMutableList().apply { add(index - 1, removeAt(index)) }) }, enabled = index > 0,
            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.KeyboardArrowUp, t("Subir"), tint = if (index > 0) p.text else p.divider) }
            androidx.compose.material3.IconButton(
                onClick = { onOrder(order.toMutableList().apply { add(index + 1, removeAt(index)) }) }, enabled = index < order.lastIndex,
            ) { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.KeyboardArrowDown, t("Descer"), tint = if (index < order.lastIndex) p.text else p.divider) }
            Switch(
                checked = onHome,
                onCheckedChange = { v -> onHidden(if (v) hidden - st else hidden + st) },
                enabled = !onHome || shownOnHome > 1,
                colors = SwitchDefaults.colors(checkedTrackColor = p.accent, checkedThumbColor = p.background, uncheckedBorderColor = p.divider, uncheckedTrackColor = p.background, uncheckedThumbColor = p.textTertiary),
            )
        }
    }
    if (order != dev.viko.listaanimes.data.settings.DEFAULT_STATUS_ORDER || hidden != dev.viko.listaanimes.data.settings.DEFAULT_HOME_HIDDEN) {
        LinkRow(t("Voltar ao padrão"), onClick = onReset)
    }
}


/**
 * Seletor de "Meus serviços de streaming": grade com o ícone de cada app (o instalado no celular; sem app,
 * a inicial), marcados primeiro, com busca. Tocar marca ou desmarca.
 */
@Composable
private fun StreamingServicesPicker(services: List<String>, mine: Set<String>, onToggle: (String) -> Unit) {
    val p = AppTheme.palette
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var query by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    // A ordem só muda ao abrir a tela (marcados primeiro), para o item não pular de lugar ao ser tocado.
    val order = remember { services.sortedWith(compareBy<String>({ it !in mine }, { it.lowercase() })) }
    val shown = order.filter { query.isBlank() || it.contains(query.trim(), ignoreCase = true) }
    // Logos do AniList para quem não tem o app instalado (o ícone do app tem preferência).
    val cnt = dev.viko.listaanimes.ui.nav.LocalContainer.current
    var logos by remember { mutableStateOf<Map<String, Pair<String?, String?>>>(emptyMap()) }
    androidx.compose.runtime.LaunchedEffect(Unit) { runCatching { logos = cnt.media.streamingIcons() } }
    Column(Modifier.padding(16.dp)) {
        Text(
            if (mine.isEmpty()) t("Marque os serviços que você assina. Eles aparecem primeiro em \"Onde assistir\".")
            else t("{0} marcados", mine.size),
            style = MaterialTheme.typography.bodySmall, color = p.textSecondary,
        )
        androidx.compose.material3.OutlinedTextField(
            query, { query = it }, singleLine = true, placeholder = { Text(t("Buscar serviço")) },
            leadingIcon = { Icon(androidx.compose.material.icons.Icons.Outlined.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), shape = RoundedCornerShape(8.dp),
        )
        val cols = 3
        shown.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { sv ->
                    val on = sv in mine
                    val icon = remember(sv) {
                        dev.viko.listaanimes.ui.components.StreamingApps.installedIcon(ctx, sv)
                            ?.let { d -> runCatching { d.toBitmap(96, 96).asImageBitmap() }.getOrNull() }
                    }
                    val border by androidx.compose.animation.animateColorAsState(if (on) p.accent else p.divider, label = "svc-border")
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                            .background(if (on) p.accent.copy(alpha = 0.12f) else p.surfaceAlt)
                            .border(if (on) 2.dp else 1.dp, border, RoundedCornerShape(8.dp))
                            .pressable(onClick = { onToggle(sv) })
                            .semantics { selected = on }
                            .padding(vertical = 12.dp, horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(44.dp)) {
                            val logo = logos[sv.lowercase()]
                            val logoBg = logo?.second?.let { h -> runCatching { Color(android.graphics.Color.parseColor(h)) }.getOrNull() }
                            if (icon != null) androidx.compose.foundation.Image(icon, null, Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)))
                            else if (logo?.first != null) Box(
                                Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(logoBg ?: p.background).padding(8.dp),
                                contentAlignment = Alignment.Center,
                            ) { coil3.compose.AsyncImage(logo.first, null, Modifier.fillMaxSize()) }
                            else Box(Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(p.background), contentAlignment = Alignment.Center) {
                                Text(sv.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = p.accent)
                            }
                            androidx.compose.animation.AnimatedVisibility(
                                on, Modifier.align(Alignment.TopEnd).offset(6.dp, (-6).dp),
                                enter = androidx.compose.animation.scaleIn(), exit = androidx.compose.animation.scaleOut(),
                            ) {
                                Box(Modifier.size(20.dp).clip(RoundedCornerShape(8.dp)).background(p.accent), contentAlignment = Alignment.Center) {
                                    Icon(androidx.compose.material.icons.Icons.Filled.Check, null, tint = p.background, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        Text(sv, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (shown.isEmpty()) Text(t("Nada encontrado."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
    }
}

/** Faixa com notas de exemplo no sistema escolhido, com um brilho da cor de destaque passando. */
@Composable
private fun ScorePreviewHero(primary: ScoreSystem, secondary: ScoreSystem?) {
    val p = AppTheme.palette
    val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "nota")
    val shift by inf.animateFloat(initialValue = 0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(6000), androidx.compose.animation.core.RepeatMode.Reverse), label = "luz")
    Box(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
            .panel(8.dp)
            .drawBehind {
                drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(listOf(p.accent.copy(alpha = 0.35f), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * (0.15f + 0.7f * shift), size.height * 0.2f), radius = size.width * 0.55f),
                    radius = size.width, center = center,
                )
            }
            .padding(horizontal = 20.dp, vertical = 22.dp),
    ) {
        Column {
            Text(t("Suas notas vão aparecer assim"), style = MaterialTheme.typography.labelLarge, color = p.textSecondary)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                listOf(95, 78, 55, 30).forEach { raw -> ScoreView(raw, null, primary, secondary, ScoreSize.Normal) }
            }
        }
    }
}

/** Opções de sistema de nota em cartões de duas colunas, cada um mostrando a mesma nota (85) naquele sistema. */
@Composable
private fun ScoreSystemGrid(options: List<ScoreSystem?>, current: ScoreSystem?, onPick: (ScoreSystem?) -> Unit) {
    val p = AppTheme.palette
    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { sys ->
                    val on = sys == current
                    val bg by androidx.compose.animation.animateColorAsState(if (on) p.accent.copy(alpha = 0.16f) else p.surfaceAlt, label = "bg")
                    val line by androidx.compose.animation.animateColorAsState(if (on) p.accent else Color.Transparent, label = "borda")
                    val lift by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0.96f, label = "escala")
                    Column(
                        Modifier.weight(1f).graphicsLayer { scaleX = lift; scaleY = lift }
                            .clip(RoundedCornerShape(8.dp)).background(bg).border(1.5.dp, line, RoundedCornerShape(8.dp))
                            .pressable(onClick = { onPick(sys) }).semantics { selected = on }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Box(Modifier.height(30.dp), contentAlignment = Alignment.CenterStart) {
                            if (sys == null) Text("–", style = MaterialTheme.typography.titleLarge, color = p.textTertiary)
                            else dev.viko.listaanimes.ui.components.ScoreGlyph(85, sys, null, 20, 24.dp, if (on) p.accent else p.text)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(sys?.label ?: t("Desligado"), style = MaterialTheme.typography.labelLarge, color = if (on) p.accent else p.textSecondary, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Acessibilidade: uma prévia viva no topo (texto, status e um cartão) que muda junto com cada opção,
 * depois tamanho do texto, negrito, contraste, cores para daltonismo e movimento.
 */
@Composable
private fun AccessibilitySection(s: dev.viko.listaanimes.data.settings.Settings) {
    val c = LocalContainer.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    // Prévia
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth()
            .panel(8.dp).padding(18.dp),
    ) {
        Text(t("Prévia"), style = MaterialTheme.typography.labelMedium, color = p.textTertiary)
        Spacer(Modifier.height(6.dp))
        Text("Bleach", style = MaterialTheme.typography.titleLarge)
        Text(t("TV · 366 episódios · 2004"), style = MaterialTheme.typography.bodyMedium, color = p.textSecondary)
        Spacer(Modifier.height(12.dp))
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            dev.viko.listaanimes.domain.ListStatus.displayOrder.forEach { st ->
                val col = dev.viko.listaanimes.ui.theme.statusColor(st)
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(col.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    dev.viko.listaanimes.ui.components.StatusIcon(st, dev.viko.listaanimes.domain.MediaKind.ANIME, col, 16.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(st.label(dev.viko.listaanimes.domain.MediaKind.ANIME), style = MaterialTheme.typography.labelMedium, color = col)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.divider))
        Spacer(Modifier.height(10.dp))
        Text(t("Assim fica o texto de apoio, como sinopses e descrições."), style = MaterialTheme.typography.bodySmall, color = p.textTertiary)
    }
    Group(t("Texto")) {
        Text(t("Tamanho do texto"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp))
        val sizes = listOf(1f to t("Normal"), 1.15f to t("Grande"), 1.3f to t("Maior"))
        Segmented(sizes.map { it.second }, sizes.indexOfFirst { kotlin.math.abs(it.first - s.textScale) < 0.01f }.coerceAtLeast(0), { i ->
            scope.launch { c.settings.setTextScale(sizes[i].first) }
        }, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        SwitchRow(t("Texto em negrito"), s.boldText, sub = t("Deixa todos os textos do app mais grossos.")) { v -> scope.launch { c.settings.setBoldText(v) } }
    }
    Group(t("Cores")) {
        SwitchRow(t("Alto contraste"), s.highContrast, sub = t("Textos de apoio e divisórias mais fortes.")) { v -> scope.launch { c.settings.setHighContrast(v) } }
        SwitchRow(t("Cores para daltonismo"), s.colorblind, sub = t("Status com cores que se distinguem com qualquer tipo de daltonismo. Cada status também tem um ícone de forma própria.")) { v -> scope.launch { c.settings.setColorblind(v) } }
        SwitchRow(t("Página da obra na cor da capa"), s.detailTint, sub = t("Desligado, todas as páginas ficam na cor do app.")) { v -> scope.launch { c.settings.setDetailTint(v) } }
    }
    Group(t("Movimento")) {
        SwitchRow(t("Menos movimento"), s.reduceMotion, sub = t("Troca de tela só com um fade curto, sem cascatas nem zoom, e o gatinho de carregamento parado. As animações do sistema continuam valendo.")) { v ->
            scope.launch { c.settings.setReduceMotion(v) }
        }
    }
    Group(t("Leitores de tela")) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        dev.viko.listaanimes.ui.components.LinkRow(t("Configurações de acessibilidade do Android"), sub = t("TalkBack, legendas e tamanho de fonte do sistema.")) {
            runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
