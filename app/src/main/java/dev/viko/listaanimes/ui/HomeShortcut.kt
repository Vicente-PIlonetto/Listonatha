package dev.viko.listaanimes.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.viko.listaanimes.MainActivity
import dev.viko.listaanimes.domain.IconRules
import dev.viko.listaanimes.i18n.t

/**
 * Trocar o ícone desativa o alias antigo, e alguns lançadores (MIUI) tiram o atalho da tela inicial.
 * Depois da troca, na próxima abertura, o app oferece fixar um atalho com o ícone novo
 * (ou só atualiza o desenho, se o atalho já estiver fixado).
 */
object HomeShortcut {
    private const val PREFS = "ui"
    private const val KEY = "pin_icon_alias"
    private const val ID = "home"

    fun markChanged(context: Context, alias: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, alias).apply()
    }

    fun offerIfPending(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val alias = prefs.getString(KEY, null) ?: return
        prefs.edit().remove(KEY).apply()
        val res = context.resources.getIdentifier(IconRules.mipmapFor(alias), "mipmap", context.packageName).takeIf { it != 0 } ?: return
        val info = ShortcutInfoCompat.Builder(context, ID)
            .setShortLabel(t("Listonatha"))
            .setIcon(IconCompat.createWithResource(context, res))
            .setIntent(Intent(Intent.ACTION_MAIN).setClass(context, MainActivity::class.java))
            .build()
        runCatching {
            val pinned = ShortcutManagerCompat.getShortcuts(context, ShortcutManagerCompat.FLAG_MATCH_PINNED).any { it.id == ID }
            if (pinned) ShortcutManagerCompat.updateShortcuts(context, listOf(info))
            else if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) ShortcutManagerCompat.requestPinShortcut(context, info, null)
        }
    }
}
