package dev.viko.listaanimes.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import dev.viko.listaanimes.data.settings.Accent

/** Troca o ícone do lançador ativando um dos activity-alias do manifesto. */
object AppIcon {
    private fun alias(accent: Accent, dark: Boolean, colored: Boolean = false): String {
        val base = ".Icon_${accent.name.lowercase()}_${if (dark) "d" else "l"}"
        return when {
            colored -> base + "_cor"
            base == MIMI -> base + "o" // o nome antigo virou o da Mimi; o contorno terracota claro ganhou outro
            else -> base
        }
    }

    private const val CCL = ".Icon_ccl"
    /**
     * Ícone padrão (Mimi). Usa o nome do padrão da v1.4.4: quem nunca trocou de ícone continua com o mesmo
     * componente depois de atualizar, e o atalho da tela inicial não some.
     */
    private const val MIMI = ".Icon_terracota_l"

    private fun all() = Accent.entries.flatMap { a -> listOf(false, true).flatMap { d -> listOf(alias(a, d), alias(a, d, colored = true)) } } + CCL + MIMI

    /** O ícone ativo agora é um de cor (nem a Mimi padrão nem o CCL)? */
    fun activeIsColor(context: Context): Boolean {
        val pm = context.packageManager
        val active = dev.viko.listaanimes.domain.IconRules.activeAliases(
            all().associateWith { pm.getComponentEnabledSetting(ComponentName(context.packageName, context.packageName + it)) }, manifestDefault = MIMI,
        )
        return active.isNotEmpty() && active.none { it == MIMI || it == CCL }
    }

    /** [ccl]: ícone CCL dos early adopters; [mimi]: ícone da Mimi (padrão). Os dois têm prioridade sobre a cor. [colored]: Mimi colorida no fundo da cor (apoiadores). */
    /** Troca o ícone; devolve o alias novo quando trocou (null se já era esse). */
    fun apply(context: Context, accent: Accent, dark: Boolean, ccl: Boolean = false, mimi: Boolean = false, colored: Boolean = false): String? {
        val pm = context.packageManager
        val target = when { ccl -> CCL; mimi -> MIMI; else -> alias(accent, dark, colored) }
        val all = all()
        val name = { a: String -> ComponentName(context.packageName, context.packageName + a) }
        // Nada a fazer se só o alvo está ativo (evita o lançador recarregar à toa).
        val active = dev.viko.listaanimes.domain.IconRules.activeAliases(all.associateWith { pm.getComponentEnabledSetting(name(it)) }, manifestDefault = MIMI)
        if (!dev.viko.listaanimes.domain.IconRules.needsChange(active, target)) return null
        pm.setComponentEnabledSetting(name(target), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        all.filter { it != target }.forEach {
            pm.setComponentEnabledSetting(name(it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
        return target
    }
}
