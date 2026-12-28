package dev.viko.listaanimes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.viko.listaanimes.i18n.AppLanguage
import dev.viko.listaanimes.i18n.I18n
import dev.viko.listaanimes.i18n.t
import dev.viko.listaanimes.ui.theme.AppTheme
import java.util.Locale

/** Idiomas: o nome na própria língua e, embaixo, no idioma atual, para quem abriu num que não lê. */
@Composable
fun LanguageList(chosen: AppLanguage, onPick: (AppLanguage) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        LanguageRow(t("Igual ao celular"), I18n.resolve(AppLanguage.SYSTEM).nativeName, chosen == AppLanguage.SYSTEM) { onPick(AppLanguage.SYSTEM) }
        dev.viko.listaanimes.ui.components.ThinDivider(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        AppLanguage.entries.filter { it != AppLanguage.SYSTEM }.forEach { l ->
            val here = Locale.forLanguageTag(l.tag).getDisplayName(I18n.locale).replaceFirstChar { it.titlecase(I18n.locale) }
            LanguageRow(l.nativeName, here.takeIf { !it.equals(l.nativeName, ignoreCase = true) }, chosen == l) { onPick(l) }
        }
    }
}

@Composable
private fun LanguageRow(name: String, sub: String?, on: Boolean, onClick: () -> Unit) {
    val p = AppTheme.palette
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectable(on, role = Role.RadioButton, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(if (on) p.accent else Color.Transparent))
        Column(Modifier.weight(1f).padding(start = 16.dp, top = 11.dp, bottom = 11.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = if (on) p.accent else p.text)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        if (on) Icon(Icons.Filled.Check, null, tint = p.accent, modifier = Modifier.padding(horizontal = 20.dp).size(20.dp))
    }
}

/** Guarda o idioma e reabre o app nele, sem repetir a animação de abertura. */
fun changeLanguage(ctx: android.content.Context, l: AppLanguage) {
    I18n.save(ctx, l)
    ctx.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).edit().putBoolean("skip_intro", true).commit()
    ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let { i ->
        ctx.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
    }
    Runtime.getRuntime().exit(0)
}
