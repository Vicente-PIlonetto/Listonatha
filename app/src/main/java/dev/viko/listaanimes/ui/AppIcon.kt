package dev.viko.listaanimes.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.toArgb
import dev.viko.listaanimes.data.settings.Accent

/** Troca o ícone do lançador ativando um dos activity-alias do manifesto. */
object AppIcon {
    private fun alias(accent: Accent, dark: Boolean, colored: Boolean = false): String {
        val base = ".Icon_${accent.iconBase.name.lowercase()}_${if (dark) "d" else "l"}"
        return when {
            colored -> base + "_cor"
            base == MIMI -> base + "o" // o nome antigo virou o da Mimi; o contorno terracota claro ganhou outro
            else -> base
        }
    }

    private const val CCL = ".Icon_ccl"
    /** Ícone da Poke: só o #1 apoiador. */
    private const val POKE = ".Icon_poke"
    /**
     * Ícone padrão (Mimi). Usa o nome do padrão da v1.4.4: quem nunca trocou de ícone continua com o mesmo
     * componente depois de atualizar, e o atalho da tela inicial não some.
     */
    private const val MIMI = ".Icon_terracota_l"
    /** Mimi colorida: só apoiadores. */
    private const val MIMI_COR = ".Icon_mimi_cor"

    private fun all() = (Accent.entries.filter { it.iconBase == it }.flatMap { a -> listOf(false, true).flatMap { d -> listOf(alias(a, d), alias(a, d, colored = true)) } } +
        dev.viko.listaanimes.domain.IconRules.orihimeAliases(Accent.entries.map { it.orihimeIcon.name.lowercase() }) + CCL + POKE + MIMI + MIMI_COR).distinct()

    /** O alias de lançador ligado agora (null se nenhum ou mais de um). */
    fun activeAlias(context: Context): String? {
        val pm = context.packageManager
        return dev.viko.listaanimes.domain.IconRules.activeAliases(
            all().associateWith { pm.getComponentEnabledSetting(ComponentName(context.packageName, context.packageName + it)) }, manifestDefault = MIMI,
        ).singleOrNull()
    }

    /** A lista de apps recentes mostra o mesmo ícone da tela inicial (o escolhido), não o ícone padrão do app. */
    fun applyToRecents(activity: android.app.Activity) {
        val alias = activeAlias(activity) ?: return
        val res = activity.resources.getIdentifier(dev.viko.listaanimes.domain.IconRules.mipmapFor(alias), "mipmap", activity.packageName)
        if (res == 0) return
        val desc = if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.app.ActivityManager.TaskDescription.Builder().setIcon(res).build()
        } else {
            val d = androidx.core.content.ContextCompat.getDrawable(activity, res) ?: return
            val size = (48 * activity.resources.displayMetrics.density).toInt()
            val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, size, size); d.draw(android.graphics.Canvas(bmp))
            @Suppress("DEPRECATION") android.app.ActivityManager.TaskDescription(null, bmp)
        }
        activity.setTaskDescription(desc)
    }

    /** O ícone ativo agora é um de cor (nem a Mimi padrão nem o CCL)? */
    fun activeIsColor(context: Context): Boolean {
        val pm = context.packageManager
        val active = dev.viko.listaanimes.domain.IconRules.activeAliases(
            all().associateWith { pm.getComponentEnabledSetting(ComponentName(context.packageName, context.packageName + it)) }, manifestDefault = MIMI,
        )
        return active.isNotEmpty() && active.none { it == MIMI || it == MIMI_COR || it == CCL || it == POKE || dev.viko.listaanimes.domain.IconRules.isOrihime(it) }
    }

    /** [ccl]: ícone CCL dos early adopters; [mimi]: ícone da Mimi (padrão). Os dois têm prioridade sobre a cor. [colored]: Mimi colorida no fundo da cor (apoiadores). */
    /** Troca o ícone; devolve o alias novo quando trocou (null se já era esse). */
    fun apply(context: Context, accent: Accent, dark: Boolean, ccl: Boolean = false, mimi: Boolean = false, colored: Boolean = false, poke: Boolean = false, orihime: Boolean = false): String? {
        val pm = context.packageManager
        val target = when {
            poke -> POKE; ccl -> CCL
            orihime -> dev.viko.listaanimes.domain.IconRules.orihimeAlias(accent.orihimeIcon.name.lowercase(), dark)
            mimi -> dev.viko.listaanimes.domain.IconRules.mimiAlias(colored)
            else -> alias(accent, dark, colored)
        }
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

    /**
     * Cor do ícone da Orihime quando o app usa o Material You: a cor do app mais próxima da do papel de parede
     * (não existe um ícone para cada cor possível). null sem Material You.
     */
    fun nearestAccent(context: Context, materialYou: Boolean, dark: Boolean): Accent? {
        if (!materialYou || android.os.Build.VERSION.SDK_INT < 31) return null
        val primary = (if (dark) androidx.compose.material3.dynamicDarkColorScheme(context) else androidx.compose.material3.dynamicLightColorScheme(context)).primary
        val argb = primary.toArgb()
        val name = dev.viko.listaanimes.domain.IconRules.nearest(argb, Accent.entries.associate { it.name to (if (dark) it.dark else it.light).toInt() })
        return Accent.entries.firstOrNull { it.name == name }
    }
}
