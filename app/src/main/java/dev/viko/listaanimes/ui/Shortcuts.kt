package dev.viko.listaanimes.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dev.viko.listaanimes.MainActivity
import dev.viko.listaanimes.R
import dev.viko.listaanimes.domain.AppShortcut
import dev.viko.listaanimes.i18n.t

/** Atalhos ao segurar o ícone: Buscar, Agenda e Minha lista. Dinâmicos para funcionar com qualquer ícone (alias) ativo. */
object Shortcuts {
    fun publish(ctx: Context) {
        val items = AppShortcut.entries.map { s ->
            val (label, icon) = when (s) {
                AppShortcut.SEARCH -> t("Buscar") to R.drawable.ic_atalho_busca
                AppShortcut.SCHEDULE -> t("Agenda") to R.drawable.ic_atalho_agenda
                AppShortcut.MY_LIST -> t("Minha lista") to R.drawable.ic_atalho_lista
            }
            ShortcutInfoCompat.Builder(ctx, s.id)
                .setShortLabel(label)
                .setIcon(IconCompat.createWithResource(ctx, icon))
                .setIntent(Intent(ctx, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
                    .putExtra(AppShortcut.EXTRA, s.id).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
                .build()
        }
        ShortcutManagerCompat.setDynamicShortcuts(ctx, items)
    }
}
