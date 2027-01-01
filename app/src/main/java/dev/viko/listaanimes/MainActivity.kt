package dev.viko.listaanimes

import android.content.Intent
import android.os.Bundle
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dev.viko.listaanimes.data.settings.Settings
import dev.viko.listaanimes.data.settings.ThemeMode
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.nav.AppRoot
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.ListaAnimesTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Obra a abrir (vinda de uma notificação). */
    private val openLink = mutableStateOf<dev.viko.listaanimes.domain.AppLink?>(null)
    private val container get() = (application as App).container
    private var latest: Settings? = null
    /** null até os selos carregarem. */
    private var earlyAdopter: Boolean? = null
    private var supporter: Boolean? = null
    private var topSupporter: Boolean? = null

    /** Voltou para o app: busca o que mudou no site ou em outro app. Sem internet, a lista guardada continua valendo, sem aviso. */
    override fun onStart() {
        super.onStart()
        if (container.auth.state.value != dev.viko.listaanimes.data.auth.SessionState.LOGGED_IN || container.auth.guestName != null) return
        container.appScope.launch { runCatching { container.lists.fullSync(minIntervalSec = 120) } }
    }

    /** O ícone só é trocado ao sair do app: trocar com o app aberto pode fechá-lo em alguns lançadores. */
    override fun onStop() {
        super.onStop()
        // O widget acompanha o que mudou com o app aberto.
        container.appScope.launch { dev.viko.listaanimes.widget.WatchingWidget.refresh(applicationContext) }
        // Recriação (troca de claro/escuro ao escolher um tema): a tela volta pelo mesmo ícone, e desligá-lo
        // agora derruba o app. O ícone muda no próximo onStop de verdade, quando a pessoa sai do app.
        if (isChangingConfigurations) return
        latest?.let { s ->
            val ccl = dev.viko.listaanimes.domain.IconRules.useCcl(s.iconCcl, earlyAdopter) ?: return@let
            val activeIsColor = s.iconMimi == null && runCatching { dev.viko.listaanimes.ui.AppIcon.activeIsColor(this) }.getOrDefault(false)
            if (activeIsColor) container.appScope.launch { container.settings.keepColorIconIfUnset() }
            val mimi = dev.viko.listaanimes.domain.IconRules.useMimi(s.iconMimi, pickedColor = s.iconAccent != null, activeIsColor = activeIsColor)
            val colored = dev.viko.listaanimes.domain.IconRules.useColored(s.iconColored, supporter) ?: return@let
            // Mesma regra do CCL: só vale para quem tem o selo (#1 apoiador); null = selos ainda não carregaram.
            val poke = s.iconPoke && dev.viko.listaanimes.ui.components.pokeIntroAvailable(this)
            // Orihime: fundo lavanda do Bleach, ou (se a pessoa quiser) a cor de destaque; com Material You, a cor do app
            // mais próxima. A camisa é sempre a original.
            val orihime = s.iconOrihime
            val iconColor = when {
                orihime && !s.orihimeFollow -> dev.viko.listaanimes.data.settings.Accent.BLEACH
                orihime && s.iconAccent == null -> dev.viko.listaanimes.ui.AppIcon.nearestAccent(this, s.materialYou, s.iconDark) ?: s.accent
                else -> s.iconAccent ?: s.accent
            }
            runCatching { dev.viko.listaanimes.ui.AppIcon.apply(this, iconColor, s.iconDark, ccl = ccl, mimi = mimi && !orihime, colored = colored, poke = poke, orihime = orihime) }
                .getOrNull()?.let { dev.viko.listaanimes.ui.HomeShortcut.markChanged(this, it) }
        }
    }

    override fun onResume() {
        super.onResume()
        dev.viko.listaanimes.ui.HomeShortcut.offerIfPending(this)
        runCatching { dev.viko.listaanimes.ui.AppIcon.applyToRecents(this) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        // O splash do sistema some rápido; a animação de abertura (Compose) continua dali.
        // Segura o splash até ler as configurações (evita piscar claro → escuro).
        val firstSettings = mutableStateOf<Settings?>(null)
        splash.setKeepOnScreenCondition { firstSettings.value == null }
        lifecycleScope.launch {
            container.myPerks.collect { earlyAdopter = dev.viko.listaanimes.domain.Selo.EARLY_ADOPTER in it; supporter = dev.viko.listaanimes.domain.Selo.APOIADOR in it; topSupporter = dev.viko.listaanimes.domain.Selo.APOIADOR_1 in it }
        }
        // Guardado para a próxima abertura: o nome da conta só chega depois do primeiro quadro.
        lifecycleScope.launch {
            container.myName.collect { n -> if (n != null) getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("lalala", dev.viko.listaanimes.domain.Lalala.isAlways(n)).apply() }
        }
        lifecycleScope.launch {
            container.settings.settings.collect { s ->
                if (firstSettings.value == null) {
                    // Primeira abertura depois de atualizar ou entrar: a abertura precisa do nome da conta, que está no aparelho.
                    if (!dev.viko.listaanimes.ui.components.IntroState.played && container.auth.state.value != dev.viko.listaanimes.data.auth.SessionState.LOGGED_OUT &&
                        !getSharedPreferences("ui", MODE_PRIVATE).contains("lalala")
                    ) dev.viko.listaanimes.ui.components.IntroState.account = kotlinx.coroutines.withTimeoutOrNull(400) { container.myName.first { it != null } }
                    firstSettings.value = s
                    // Só as imagens da abertura escolhida, preparadas fora da tela principal.
                    if (!dev.viko.listaanimes.ui.components.IntroState.played) launch(kotlinx.coroutines.Dispatchers.Default) {
                        when {
                            s.introShikai -> runCatching { dev.viko.listaanimes.ui.components.ShikaiAssets.preload(applicationContext) }
                            s.introPoke -> runCatching { dev.viko.listaanimes.ui.components.PokeSprites.load(applicationContext) }
                        }
                    }
                }
                latest = s
                applySystemNightMode(s.theme)
            }
        }
        splash.setOnExitAnimationListener { v ->
            v.view.animate().alpha(0f).setDuration(120).withEndAction { v.remove() }.start()
        }
        super.onCreate(savedInstanceState)
        // Reaberto pela troca de idioma: sem repetir a abertura.
        getSharedPreferences("ui", MODE_PRIVATE).let { ui -> if (ui.getBoolean("skip_intro", false)) { ui.edit().remove("skip_intro").apply(); dev.viko.listaanimes.ui.components.IntroState.played = true } }
        // Recriar a tela (tema, rotação) não reabre o link ou atalho que abriu o app.
        if (savedInstanceState == null) handleIntent(intent)
        runCatching { dev.viko.listaanimes.ui.Shortcuts.publish(this) }
        setContent {
            val first = firstSettings.value ?: return@setContent
            val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = first)
            val shown = settings.shown()
            val dark = when (settings.theme) {
                ThemeMode.SYSTEM -> (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.OLED, ThemeMode.OLED_PLUS -> true
            }
            androidx.compose.runtime.LaunchedEffect(dark, settings.oled, settings.theme, settings.accent, settings.materialYou, settings.vytraGlass, shown.vytraStyle, settings.highContrast) {
                val black = settings.oled || settings.theme == ThemeMode.OLED || settings.theme == ThemeMode.OLED_PLUS
                val blue = settings.accent == dev.viko.listaanimes.data.settings.Accent.VYTRA && !settings.materialYou
                val bg = if (shown.vytraStyle || (blue && !(dark && black))) when {
                    // Com transparência, as barras do sistema deixam ver o tom do fundo.
                    shown.vytraStyle && settings.vytraGlass != dev.viko.listaanimes.data.settings.Glass.OFF && !settings.highContrast -> android.graphics.Color.TRANSPARENT
                    dark && black -> 0xFF000000.toInt()
                    blue -> if (dark) 0xFF10141C.toInt() else 0xFFEEF2F7.toInt()
                    else -> if (dark) 0xFF161616.toInt() else 0xFFF6F4EF.toInt()
                } else if (dark) (if (settings.oled || settings.theme == ThemeMode.OLED || settings.theme == ThemeMode.OLED_PLUS) 0xFF000000.toInt() else 0xFF161616.toInt()) else 0xFFF6F4EF.toInt()
                val style = if (dark) SystemBarStyle.dark(bg) else SystemBarStyle.light(bg, bg)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            // OLED+ é dos apoiadores: sem o selo (ou antes de os selos carregarem), vira o OLED comum.
            val themePerks by container.myPerks.collectAsStateWithLifecycle(initialValue = null)
            val theme = if (settings.theme == ThemeMode.OLED_PLUS && themePerks?.contains(dev.viko.listaanimes.domain.Selo.APOIADOR) != true) ThemeMode.OLED else settings.theme
            dev.viko.listaanimes.ui.theme.A11y.reduceMotion = settings.reduceMotion
            dev.viko.listaanimes.ui.theme.A11y.colorblind = settings.colorblind
            ListaAnimesTheme(
                theme, settings.accent, settings.materialYou, settings.oled, bleed = settings.plusBleed,
                textScale = settings.textScale, highContrast = settings.highContrast, colorblind = settings.colorblind, bold = settings.boldText, font = settings.font, vytra = settings.vytraGlass.takeIf { shown.vytraStyle }, minimal = settings.minimal, colorful = shown.colorful,
            ) {
                CompositionLocalProvider(LocalSettings provides shown, dev.viko.listaanimes.ui.components.LocalChosenSettings provides settings, LocalContainer provides container) {
                    androidx.compose.foundation.layout.Box {
                        // Atualização obrigatória: o app não é montado por baixo da tela de bloqueio.
                        val update by container.updates.decision.collectAsStateWithLifecycle()
                        // Com a intro, o primeiro quadro é só ela (sai do splash na hora); o app é montado
                        // por baixo no quadro seguinte, enquanto a intro ainda está parada.
                        var appReady by androidx.compose.runtime.remember { mutableStateOf(dev.viko.listaanimes.ui.components.IntroState.played) }
                        if (!appReady) androidx.compose.runtime.LaunchedEffect(Unit) {
                            repeat(2) { androidx.compose.runtime.withFrameNanos { } }
                            appReady = true
                        }
                        if (appReady && update !is dev.viko.listaanimes.domain.UpdateDecision.Required) {
                            AppRoot(openLink = openLink.value, onLinkOpened = { openLink.value = null })
                        }
                        dev.viko.listaanimes.ui.screens.UpdateGate()
                        // Conquistas: verifica a cada sincronização e quando um segredo é achado; o aviso desce no topo.
                        val lastSync by container.settings.lastSync.collectAsStateWithLifecycle(initialValue = 0L)
                        androidx.compose.runtime.LaunchedEffect(lastSync) { if (lastSync > 0) container.achievements.refresh() }
                        androidx.compose.runtime.LaunchedEffect(settings.eggsFound) { container.achievements.check() }
                        dev.viko.listaanimes.ui.components.AchievementToastHost(container.achievements.unlocked)
                        dev.viko.listaanimes.ui.components.CrashReportPrompt()
                        // Atualização baixada com o app em segundo plano: ao voltar, abre a instalação.
                        val download by container.downloads.state.collectAsStateWithLifecycle()
                        androidx.compose.runtime.LaunchedEffect(download) {
                            if (download is dev.viko.listaanimes.domain.DownloadState.Ready) container.downloads.installIfPending()
                        }
                        var intro by androidx.compose.runtime.remember { mutableStateOf(!dev.viko.listaanimes.ui.components.IntroState.played) }
                        androidx.compose.runtime.SideEffect { dev.viko.listaanimes.ui.components.Warmup.active = intro }
                        if (intro) {
                            val perks by container.myPerks.collectAsStateWithLifecycle(initialValue = null)
                            dev.viko.listaanimes.ui.components.IntroOverlay(
                                supporter = perks?.let { dev.viko.listaanimes.domain.Selo.APOIADOR in it && settings.introFull },
                                onDone = { intro = false },
                                // Liberada para todos pelo #1 apoiador; só existe nos builds com os sprites.
                                poke = settings.introPoke &&
                                    androidx.compose.runtime.remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(this@MainActivity) },
                                // Pública: não depende de selo, login nem internet.
                                shikai = settings.introShikai,
                                sound = settings.introSound,
                                lalala = androidx.compose.runtime.remember { dev.viko.listaanimes.ui.components.IntroState.lalala(this@MainActivity) },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        intent.data?.let { uri ->
            if (container.auth.handleRedirect(uri)) {
                lifecycleScope.launch { runCatching { container.lists.fullSync() } }
            } else {
                dev.viko.listaanimes.domain.AniListLink.parse(uri.scheme, uri.host, uri.pathSegments)?.let { openLink.value = it }
            }
        }
        dev.viko.listaanimes.domain.AppShortcut.fromExtra(intent.getStringExtra(dev.viko.listaanimes.domain.AppShortcut.EXTRA))?.let { openLink.value = it }
        if (intent.getBooleanExtra(EXTRA_INSTALL_UPDATE, false)) container.downloads.installNow()
        val id = intent.getIntExtra(EXTRA_MEDIA_ID, -1)
        if (id > 0) openLink.value = dev.viko.listaanimes.domain.AppLink.Media(id)
    }

    /** Android 12+: o splash do sistema segue o tema escolhido no app. */
    private fun applySystemNightMode(mode: ThemeMode) {
        if (android.os.Build.VERSION.SDK_INT < 31) return
        val ui = getSystemService(android.app.UiModeManager::class.java) ?: return
        // Só avisa o sistema quando muda: aplicar de novo recria a tela e o splash volta.
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        if (prefs.getString("night_mode", null) == mode.name) return
        prefs.edit().putString("night_mode", mode.name).apply()
        val want = when (mode) {
            ThemeMode.SYSTEM -> android.app.UiModeManager.MODE_NIGHT_AUTO
            ThemeMode.LIGHT -> android.app.UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK, ThemeMode.OLED, ThemeMode.OLED_PLUS -> android.app.UiModeManager.MODE_NIGHT_YES
        }
        runCatching { ui.setApplicationNightMode(want) }
    }

    companion object {
        const val EXTRA_MEDIA_ID = "media_id"
        const val EXTRA_INSTALL_UPDATE = "install_update"
    }
}
