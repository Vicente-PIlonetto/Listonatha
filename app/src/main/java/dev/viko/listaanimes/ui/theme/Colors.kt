package dev.viko.listaanimes.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.core.graphics.ColorUtils
import dev.viko.listaanimes.domain.ListStatus

/**
 * Opções de acessibilidade lidas fora da composição (transições de tela, cores de status, loaders).
 * O MainActivity atualiza a cada mudança nas configurações; a paleta também muda, e isso recompõe quem usa as cores.
 */
object A11y {
    @Volatile var reduceMotion = false
    @Volatile var colorblind = false
}

/** Cor de cada status (inspirada nas cores do próprio AniList), ajustada para claro e escuro. */
fun statusColor(status: ListStatus, dark: Boolean): Color = if (A11y.colorblind) Color(
    // Okabe–Ito: azul, laranja, verde-azulado, amarelo, vermelhão e roxo-avermelhado, distinguíveis com daltonismo.
    when (status) {
        ListStatus.CURRENT -> if (dark) 0xFF56B4E9 else 0xFF0072B2
        ListStatus.PLANNING -> if (dark) 0xFFE69F00 else 0xFFA86F00
        ListStatus.COMPLETED -> if (dark) 0xFF2BC39A else 0xFF007A58
        ListStatus.PAUSED -> if (dark) 0xFFF0E442 else 0xFF857A00
        ListStatus.DROPPED -> if (dark) 0xFFF07A3A else 0xFFB34E00
        ListStatus.REPEATING -> if (dark) 0xFFCC79A7 else 0xFF9C4A7A
    },
) else Color(
    when (status) {
        ListStatus.CURRENT -> if (dark) 0xFF4FB3F0 else 0xFF1C79B8
        ListStatus.PLANNING -> if (dark) 0xFFF2A65E else 0xFFB8641C
        ListStatus.COMPLETED -> if (dark) 0xFF6FD07A else 0xFF2E8A3B
        ListStatus.PAUSED -> if (dark) 0xFFF0CC4F else 0xFF9A7A0B
        ListStatus.DROPPED -> if (dark) 0xFFEC6F82 else 0xFFB83248
        ListStatus.REPEATING -> if (dark) 0xFFA98AF2 else 0xFF6B45C2
    },
)

/**
 * Cor da capa (o AniList manda em hex) ajustada para ter contraste com o fundo:
 * clara no tema escuro, escura no tema claro, e com saturação mínima.
 */
fun coverTint(hex: String?, dark: Boolean, fallback: Color): Color {
    val argb = hex?.let { runCatching { android.graphics.Color.parseColor(it) }.getOrNull() } ?: return fallback
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(argb, hsl)
    if (hsl[1] < 0.12f) return fallback // capa quase cinza: usa o destaque do tema
    // No claro, escurecer demais deixava a cor barrenta: mais saturação e um pouco mais de luz.
    hsl[1] = if (dark) hsl[1].coerceIn(0.40f, 0.85f) else hsl[1].coerceIn(0.58f, 0.95f)
    hsl[2] = if (dark) hsl[2].coerceIn(0.62f, 0.75f) else hsl[2].coerceIn(0.38f, 0.47f)
    return Color(ColorUtils.HSLToColor(hsl))
}

val Palette.isDark: Boolean get() = background.luminance() < 0.5f

@Composable
fun rememberCoverTint(hex: String?): Color {
    val p = AppTheme.palette
    return remember(hex, p.isDark, p.accent) { coverTint(hex, p.isDark, p.accent) }
}

/** Paleta da tela de uma obra: destaque = cor da capa, fundo levemente tingido. */
fun Palette.tinted(tint: Color, amount: Float = 0.09f): Palette = copy(
    accent = tint,
    background = tint.copy(alpha = amount).compositeOver(background),
    surfaceAlt = tint.copy(alpha = amount + 0.07f).compositeOver(background),
    divider = tint.copy(alpha = 0.14f).compositeOver(divider),
    solid = null, backdrop = null,
)

@Composable
// Lê p.colorblind para recompor quando a opção de daltonismo muda (a cor em si vem de A11y).
fun statusColor(status: ListStatus): Color = AppTheme.palette.let { p -> if (p.colorblind != A11y.colorblind) A11y.colorblind = p.colorblind; statusColor(status, p.isDark) }
