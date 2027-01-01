package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.data.settings.AppFont
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.components.LocalSettings
import dev.viko.listaanimes.ui.components.Segmented
import dev.viko.listaanimes.ui.components.themeShape
import dev.viko.listaanimes.ui.nav.LocalContainer
import dev.viko.listaanimes.ui.theme.AppTheme
import dev.viko.listaanimes.ui.theme.family
import kotlinx.coroutines.launch

/** Fonte, tamanho e negrito: em Acessibilidade e nos primeiros passos. */
@Composable
internal fun TextOptions() {
    val c = LocalContainer.current
    val s = LocalSettings.current
    val p = AppTheme.palette
    val scope = rememberCoroutineScope()
    Text(t("Fonte"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp))
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppFont.entries.forEach { f ->
            val on = f == s.font
            val shape = themeShape(6.dp)
            Column(
                Modifier.weight(1f).clip(shape).background(if (on) p.accent.copy(alpha = 0.14f) else p.surfaceAlt)
                    .border(1.5.dp, if (on) p.accent else Color.Transparent, shape)
                    .clickable(role = Role.RadioButton) { scope.launch { c.settings.setFont(f) } }.semantics { selected = on }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Aa", style = MaterialTheme.typography.titleLarge.copy(fontFamily = f.family, fontSize = 26.sp, lineHeight = 32.sp))
                Text(f.label, style = MaterialTheme.typography.labelMedium, color = if (on) p.text else p.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    Text(t("Tamanho do texto"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp))
    val sizes = listOf(1f to t("Normal"), 1.15f to t("Grande"), 1.3f to t("Maior"))
    Segmented(sizes.map { it.second }, sizes.indexOfFirst { kotlin.math.abs(it.first - s.textScale) < 0.01f }.coerceAtLeast(0), { i ->
        scope.launch { c.settings.setTextScale(sizes[i].first) }
    }, Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
    SwitchRow(t("Texto em negrito"), s.boldText, sub = t("Deixa todos os textos do app mais grossos.")) { v -> scope.launch { c.settings.setBoldText(v) } }
}
