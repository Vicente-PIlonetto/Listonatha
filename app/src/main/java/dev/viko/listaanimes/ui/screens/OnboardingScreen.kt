package dev.viko.listaanimes.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.data.settings.Look
import dev.viko.listaanimes.data.sync.Notifier
import dev.viko.listaanimes.domain.Onboarding
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.buttonGlow
import dev.viko.listaanimes.ui.components.themeShape
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** Guardado fora do DataStore: precisa estar pronto no primeiro quadro e sobreviver à troca de idioma, que reabre o app. */
class OnboardingStore(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("ui", Context.MODE_PRIVATE)
    var done: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(v) { prefs.edit().putBoolean("onboarding_done", v).apply() }
    var step: Int
        get() = Onboarding.step(prefs.getInt("onboarding_step", 0))
        set(v) { prefs.edit().putInt("onboarding_step", v).commit() }
}

/** Primeiros passos: idioma, tema, texto, lista e um teste dos gestos, com o app em miniatura mudando junto. Tudo pode mudar depois em Configurações. [preview]: aberto pelo debug, não guarda o passo. */
@Composable
fun OnboardingScreen(preview: Boolean = false, onDone: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalContainer.current
    val s = LocalSettings.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    val store = remember { OnboardingStore(ctx) }
    var step by remember { mutableIntStateOf(if (preview) 0 else store.step) }
    fun go(to: Int) { step = to; if (!preview) store.step = to }
    fun finish() { if (!preview) store.done = true; onDone() }
    val demo = remember { DemoState() }
    val scroll = rememberScrollState()
    androidx.compose.runtime.LaunchedEffect(step) { scroll.scrollTo(0) }
    BackHandler(enabled = step > 0) { go(step - 1) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) scope.launch { c.settings.setNotifyEpisodes(true) } }

    Column(Modifier.fillMaxSize().background(p.background).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(Onboarding.STEPS) { i -> Box(Modifier.weight(1f).height(3.dp).background(if (i <= step) p.accent else p.divider)) }
        }
        MiniApp(demo, Modifier.padding(horizontal = 20.dp))
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            val (title, sub) = when (step) {
                0 -> t("Em que idioma?") to t("O app reabre rapidinho ao trocar.")
                1 -> t("Escolha um tema") to t("Muda na hora. Depois dá para ajustar cada detalhe.")
                2 -> t("Como fica melhor de ler?") to t("Veja a miniatura mudar a cada escolha.")
                3 -> t("Como você quer a sua lista?") to t("Tudo isso também está em Configurações.")
                else -> t("Agora experimente") to t("São obras de exemplo: pode mexer à vontade na miniatura.")
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = p.textSecondary, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp))
            when (step) {
                0 -> { val chosen = remember { I18n.chosen(ctx) }; LanguageList(chosen) { if (it != chosen) changeLanguage(ctx, it) } }
                1 -> {
                    val poke = remember { dev.viko.listaanimes.ui.components.pokeIntroAvailable(ctx) }
                    LookPicker(Look.available(emptySet(), poke), Look.current(s)) { l -> scope.launch { c.settings.applyLook(l) } }
                    VytraStyleGroup()
                }
                2 -> {
                    TextOptions()
                    Text(t("Idioma dos títulos"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp))
                    TitleLanguagePicker(s.titleLanguage, sample = dev.viko.listaanimes.domain.OnboardingDemo.entries.first().media) { l -> scope.launch { c.settings.setTitleLanguage(l, fromAccount = false) } }
                }
                3 -> {
                    SwitchRow(t("Capas em grade"), s.gridLayout, sub = t("Desligado, as obras aparecem em linhas.")) { v -> scope.launch { c.settings.setGridLayout(v) } }
                    SwitchRow(t("Avisar quando sair episódio"), s.notifyEpisodes, sub = t("Só das obras que você está vendo.")) { v ->
                        if (v && Build.VERSION.SDK_INT >= 33 && !Notifier.hasPermission(ctx)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else scope.launch { c.settings.setNotifyEpisodes(v) }
                    }
                }
                else -> DemoTasks(demo.done)
            }
        }
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) TextButton(onClick = { go(step - 1) }) { Text(t("Voltar"), color = p.textSecondary) }
            if (step < Onboarding.STEPS - 1) TextButton(onClick = ::finish) { Text(t("Pular"), color = p.textSecondary) }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { if (step == Onboarding.STEPS - 1) finish() else go(step + 1) }, shape = themeShape(), modifier = Modifier.height(48.dp).buttonGlow(),
                colors = ButtonDefaults.buttonColors(containerColor = p.accent, contentColor = p.background),
            ) { Text(if (step == Onboarding.STEPS - 1) t("Começar") else t("Continuar")) }
        }
    }
}
