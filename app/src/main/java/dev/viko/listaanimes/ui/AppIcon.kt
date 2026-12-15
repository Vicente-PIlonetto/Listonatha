package dev.viko.listaanimes.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dev.viko.listaanimes.data.settings.Accent

/** Troca o ícone do lançador ativando um dos activity-alias do manifesto. */
object AppIcon {
    private fun alias(accent: Accent, dark: Boolean) = ".Icon_${accent.name.lowercase()}_${if (dark) "d" else "l"}"

    private const val CCL = ".Icon_ccl"
    private const val MIMI = ".Icon_mimi"

    /** [ccl]: ícone CCL dos early adopters; [mimi]: ícone da Mimi (padrão). Os dois têm prioridade sobre a cor. */
    fun apply(context: Context, accent: Accent, dark: Boolean, ccl: Boolean = false, mimi: Boolean = false) {
        val pm = context.packageManager
        val target = when { ccl -> CCL; mimi -> MIMI; else -> alias(accent, dark) }
        val all = Accent.entries.flatMap { a -> listOf(alias(a, false), alias(a, true)) } + CCL + MIMI
        val name = { a: String -> ComponentName(context.packageName, context.packageName + a) }
        // Nada a fazer se já é o ativo (evita o lançador recarregar à toa).
        val current = all.firstOrNull { a ->
            when (pm.getComponentEnabledSetting(name(a))) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> a == MIMI
                else -> false
            }
        }
        if (current == target) return
        pm.setComponentEnabledSetting(name(target), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        all.filter { it != target }.forEach {
            pm.setComponentEnabledSetting(name(it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}
