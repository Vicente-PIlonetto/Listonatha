package dev.viko.listaanimes.ui.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.viko.listaanimes.R
import dev.viko.listaanimes.data.settings.ThemeMode
import dev.viko.listaanimes.data.settings.Accent
import dev.viko.listaanimes.data.settings.Glass
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

val PlexSans = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
)

val PlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
)

/** Cores além do esquema do Material: uma cor de destaque e tons de cinza quente. */
@Immutable
data class Palette(
    val accent: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val surfaceAlt: Color,
    val background: Color,
    /** Só para recompor quem usa cores de status quando a opção de daltonismo muda. */
    val colorblind: Boolean = false,
    /** Versão sem transparência de [surfaceAlt], para o que fica por cima de outro conteúdo (menus, cartão arrastado). */
    val solid: Color? = null,
    /** Tom do alto do fundo, que aparece através dos cartões (tema Vytra com transparência). */
    val backdrop: Color? = null,
    val barAlpha: Float = 1f,
    /** Borda fina dos cartões e botões; só o Vytra tem, e com ela vêm os cantos mais retos. */
    val edge: Color? = null,
    /** Força da luz em volta, na cor de destaque (0 = sem luz). */
    val glow: Float = 0f,
    /** Modo minimalista: sem fundo de cartão. */
    val flat: Boolean = false,
    /** Estilo colorido: cada parte da tela usa uma cor (ver [at]). */
    val colorful: Boolean = false,
) {
    private val variants: List<Palette> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val dark = background.luminance() < 0.5f
        (if (dark) RAINBOW_DARK else RAINBOW_LIGHT).map { hue ->
            fun Color.dye(t: Float) = androidx.compose.ui.graphics.lerp(this, hue.copy(alpha = alpha), t)
            copy(
                accent = hue, text = text.dye(0.35f), textSecondary = textSecondary.dye(if (dark) 0.5f else 0.8f), textTertiary = textTertiary.dye(0.5f),
                divider = divider.dye(0.45f), surfaceAlt = surfaceAlt.dye(if (dark) 0.16f else 0.1f), solid = solid?.dye(if (dark) 0.16f else 0.1f),
                edge = edge?.let { hue.copy(alpha = 0.45f) }, colorful = false,
            )
        }
    }

    /** As cores da parte [i]; fora do estilo colorido, sempre as mesmas. */
    fun at(i: Int): Palette = if (colorful) variants[i.mod(variants.size)] else this

    /** Raio no formato do tema. Acima de 8 dp é retrato ou círculo: não muda. */
    fun corner(radius: Dp): Dp = if (edge != null && radius <= 8.dp) minOf(radius, 2.dp) else radius

    val surfaceSolid: Color get() = solid ?: surfaceAlt

    /** Fundo das telas: a cor do tema ou, com transparência, o tom do alto descendo até ela. */
    fun DrawScope.drawBackdrop() {
        val tint = backdrop
        if (tint == null || size.minDimension < 1f) { drawRect(background); return }
        // Desenhado uma vez em tamanho pequeno e ampliado: dois degradês na tela inteira pesavam em todo quadro.
        val img = BackdropCache.get(background, tint, size)
        drawImage(img, dstSize = androidx.compose.ui.unit.IntSize(kotlin.math.ceil(size.width).toInt(), kotlin.math.ceil(size.height).toInt()), filterQuality = androidx.compose.ui.graphics.FilterQuality.Low)
    }

    internal fun DrawScope.paintBackdrop() {
        drawRect(background)
        // Duas luzes nos cantos, como no Vytra UI; os cartões translúcidos deixam elas passarem.
        backdrop?.let {
            val far = size.maxDimension * 0.6f
            drawRect(Brush.radialGradient(listOf(it, background.copy(alpha = 0f)), androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.08f), far))
            drawRect(Brush.radialGradient(listOf(it, background.copy(alpha = 0f)), androidx.compose.ui.geometry.Offset(size.width, size.height * 0.85f), far * 0.8f))
        }
    }
}

/** Uma volta no arco-íris; as claras são para fundo escuro e as fechadas, para fundo claro. */
private val RAINBOW_DARK = listOf(0xFFFF7B7B, 0xFFFFA24C, 0xFFFFD93D, 0xFF6BE675, 0xFF3DDCD6, 0xFF6DB8FF, 0xFFBC9CFF, 0xFFFF7AC6).map { Color(it) }
private val RAINBOW_LIGHT = listOf(0xFFBC0022, 0xFF9A4300, 0xFF715A00, 0xFF006C25, 0xFF006863, 0xFF0059BE, 0xFF7800F7, 0xFFB3006C).map { Color(it) }

private object BackdropCache {
    private var key: Any? = null
    private var image: androidx.compose.ui.graphics.ImageBitmap? = null

    fun get(background: Color, tint: Color, size: androidx.compose.ui.geometry.Size): androidx.compose.ui.graphics.ImageBitmap {
        val w = (size.width / 8).toInt().coerceAtLeast(1)
        val h = (size.height / 8).toInt().coerceAtLeast(1)
        val k = listOf(background, tint, w, h)
        image?.let { if (key == k) return it }
        val bmp = androidx.compose.ui.graphics.ImageBitmap(w, h)
        val area = androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())
        val colors = LightPalette.copy(background = background, backdrop = tint)
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(bmp), area) {
            with(colors) { paintBackdrop() }
        }
        key = k; image = bmp
        return bmp
    }
}

private fun glowOf(glass: Glass, dark: Boolean) = when (glass) { Glass.OFF -> 0f; Glass.LIGHT -> if (dark) 0.4f else 0.3f; Glass.STRONG -> if (dark) 0.75f else 0.5f }

/** Cores do Vytra UI, sem o estilo (ver [vytraStyled]). */
private fun vytraColors(dark: Boolean, black: Boolean): Palette = if (dark) Palette(
    accent = Color(0xFF8BBCEA), text = Color(0xFFF1F5F9), textSecondary = Color(0xFFAEB9CB), textTertiary = Color(0xFF8A96AB),
    divider = if (black) Color(0xFF222A37) else Color(0xFF2A3344), surfaceAlt = if (black) Color(0xFF11151C) else Color(0xFF1A1F29),
    background = if (black) Color.Black else Color(0xFF10141C),
) else Palette(
    accent = Color(0xFF2A6399), text = Color(0xFF10141C), textSecondary = Color(0xFF465163), textTertiary = Color(0xFF657186),
    divider = Color(0xFFCBD5E1), surfaceAlt = Color(0xFFE2E9F1), background = Color(0xFFEEF2F7),
)

/** Tema Vytra UI completo: as cores e o estilo. */
fun vytraPalette(dark: Boolean, black: Boolean, glass: Glass): Palette = vytraColors(dark, black).vytraStyled(dark, glass)

/**
 * Estilo Vytra sobre qualquer paleta: cantos retos, borda fina, luz na cor de destaque e transparência.
 * No preto puro não há tom de fundo para aparecer: os cartões ficam sólidos e só a luz muda.
 */
fun Palette.vytraStyled(dark: Boolean, glass: Glass): Palette {
    val base = copy(edge = (if (dark) Color.White else Color(0xFF10141C)).copy(alpha = if (dark) 0.14f else 0.12f), glow = glowOf(glass, dark))
    if (glass == Glass.OFF || background == Color.Black) return base
    val strong = glass == Glass.STRONG
    return base.copy(
        // O fundo tingido tira contraste do texto de apoio: ele se aproxima do texto principal para compensar.
        textSecondary = androidx.compose.ui.graphics.lerp(textSecondary, text, 0.25f),
        solid = surfaceAlt,
        surfaceAlt = if (dark) androidx.compose.ui.graphics.lerp(Color.White, accent, 0.5f).copy(alpha = if (strong) 0.11f else 0.08f) else Color.White.copy(alpha = if (strong) 0.45f else 0.6f),
        backdrop = androidx.compose.ui.graphics.lerp(background, accent, if (dark) (if (strong) 0.13f else 0.08f) else (if (strong) 0.12f else 0.08f)),
        barAlpha = if (strong) 0.82f else 0.92f,
    )
}

/** Paleta das cores fixas do app, sem Material You nem OLED+. */
fun basePalette(dark: Boolean, accent: Accent, black: Boolean): Palette {
    if (accent == Accent.VYTRA) return vytraColors(dark, black)
    val p = (if (dark) DarkPalette else LightPalette).copy(accent = Color(if (dark) accent.dark else accent.light))
    return if (dark && black) p.copy(background = Color.Black, surfaceAlt = Color(0xFF121212), divider = Color(0xFF222222)) else p
}

private val VytraShapes = androidx.compose.material3.Shapes(
    extraSmall = RoundedCornerShape(2.dp), small = RoundedCornerShape(2.dp), medium = RoundedCornerShape(2.dp),
    large = RoundedCornerShape(4.dp), extraLarge = RoundedCornerShape(4.dp),
)

private val LightPalette = Palette(
    accent = Color(0xFFA4502F),
    text = Color(0xFF1F1D1A),
    textSecondary = Color(0xFF6E6961),
    textTertiary = Color(0xFF9C968C),
    divider = Color(0xFFE2DDD3),
    surfaceAlt = Color(0xFFEDEAE3),
    background = Color(0xFFF6F4EF),
)

private val DarkPalette = Palette(
    accent = Color(0xFFD98A66),
    text = Color(0xFFECE8E1),
    textSecondary = Color(0xFFA59F95),
    textTertiary = Color(0xFF746F67),
    divider = Color(0xFF2A2826),
    surfaceAlt = Color(0xFF1F1E1D),
    background = Color(0xFF161616),
)

val LocalPalette = staticCompositionLocalOf { LightPalette }

private fun scheme(p: Palette, dark: Boolean, onAccentOverride: Color? = null): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val onAccent = onAccentOverride ?: if (dark) Color(0xFF161616) else Color.White
    return base.copy(
        primary = p.accent, onPrimary = onAccent,
        primaryContainer = p.surfaceSolid, onPrimaryContainer = p.text,
        secondary = p.textSecondary, onSecondary = p.background,
        secondaryContainer = p.surfaceSolid, onSecondaryContainer = p.text,
        tertiary = p.textSecondary, onTertiary = p.background,
        tertiaryContainer = p.surfaceSolid, onTertiaryContainer = p.text,
        background = p.background, onBackground = p.text,
        surface = p.background, onSurface = p.text,
        surfaceVariant = p.surfaceSolid, onSurfaceVariant = p.textSecondary,
        surfaceTint = p.background,
        surfaceDim = p.background, surfaceBright = p.background,
        surfaceContainerLowest = p.background, surfaceContainerLow = p.background,
        surfaceContainer = p.background, surfaceContainerHigh = p.surfaceSolid, surfaceContainerHighest = p.surfaceSolid,
        inverseSurface = p.text, inverseOnSurface = p.background, inversePrimary = p.accent,
        outline = p.textTertiary, outlineVariant = p.divider,
        error = if (dark) Color(0xFFE08A7E) else Color(0xFFA33B2E),
        scrim = Color.Black,
    )
}

/** A família de cada opção de fonte. */
val dev.viko.listaanimes.data.settings.AppFont.family: FontFamily get() = when (this) {
    dev.viko.listaanimes.data.settings.AppFont.APP -> PlexSans
    dev.viko.listaanimes.data.settings.AppFont.PHONE -> FontFamily.Default
    dev.viko.listaanimes.data.settings.AppFont.SERIF -> FontFamily.Serif
}

private fun typography(family: FontFamily): Typography {
    fun s(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = (size * 1.35).toInt()) =
        TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)
    return Typography(
        displaySmall = s(30, FontWeight.SemiBold),
        headlineLarge = s(28, FontWeight.SemiBold),
        headlineMedium = s(24, FontWeight.SemiBold),
        headlineSmall = s(21, FontWeight.SemiBold),
        titleLarge = s(20, FontWeight.SemiBold),
        titleMedium = s(16, FontWeight.SemiBold),
        titleSmall = s(14, FontWeight.SemiBold),
        bodyLarge = s(16, line = 24),
        bodyMedium = s(14, line = 20),
        bodySmall = s(12, line = 16),
        labelLarge = s(14, FontWeight.Medium),
        labelMedium = s(12, FontWeight.Medium),
        labelSmall = s(11, FontWeight.Medium),
    )
}

/** Números, progresso e notas: IBM Plex Mono com algarismos tabulares. */
object Mono {
    fun style(size: Int, weight: FontWeight = FontWeight.Normal) =
        TextStyle(fontFamily = PlexMono, fontWeight = weight, fontSize = size.sp, fontFeatureSettings = "tnum")
}

/** Paleta a partir do Material You (cores do papel de parede). */
private fun fromDynamic(d: ColorScheme, dark: Boolean) = Palette(
    accent = d.primary,
    text = d.onSurface,
    textSecondary = d.onSurfaceVariant,
    textTertiary = d.outline,
    divider = d.outlineVariant.copy(alpha = if (dark) 0.6f else 0.8f),
    surfaceAlt = d.surfaceContainerHigh,
    background = d.surface,
)

fun buildPalette(
    context: android.content.Context,
    dark: Boolean,
    accent: Accent,
    materialYou: Boolean,
    oled: Boolean,
    plus: Boolean = false,
    bleed: Boolean = false,
): Palette {
    val dynamic = materialYou && android.os.Build.VERSION.SDK_INT >= 31
    var p = if (dynamic) {
        fromDynamic(if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context), dark)
    } else basePalette(dark, accent, oled)
    if (dynamic && dark && oled) p = p.copy(background = Color.Black, surfaceAlt = Color(0xFF121212), divider = Color(0xFF222222))
    // OLED+: o destaque tinge o resto, como no Material You (fundo continua preto puro).
    if (dark && plus && (dynamic || accent != Accent.VYTRA)) {
        val a = p.accent
        fun mix(base: Color, amount: Float) = androidx.compose.ui.graphics.lerp(base, a, amount)
        p = p.copy(
            // Com "vazar a cor", o fundo deixa o preto puro e pega um pouco do destaque.
            background = if (bleed) mix(Color.Black, 0.07f) else Color.Black,
            surfaceAlt = mix(Color(0xFF0E0E0E), if (bleed) 0.22f else 0.16f),
            divider = mix(Color(0xFF1C1C1C), 0.28f),
            text = mix(Color(0xFFF2F0EC), 0.08f),
            textSecondary = mix(Color(0xFFA8A39B), 0.35f),
            textTertiary = mix(Color(0xFF6E6A64), 0.35f),
        )
    }
    return p
}

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK, ThemeMode.OLED, ThemeMode.OLED_PLUS -> true
}

@Composable
fun ListaAnimesTheme(
    mode: ThemeMode,
    accent: Accent = Accent.TERRACOTA,
    materialYou: Boolean = false,
    oled: Boolean = false,
    bleed: Boolean = false,
    textScale: Float = 1f,
    highContrast: Boolean = false,
    colorblind: Boolean = false,
    bold: Boolean = false,
    font: dev.viko.listaanimes.data.settings.AppFont = dev.viko.listaanimes.data.settings.AppFont.APP,
    /** Estilo Vytra: quanto de transparência e luz; null = estilo desligado. */
    vytra: Glass? = null,
    minimal: Boolean = false,
    colorful: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = isDark(mode)
    val ctx = LocalContext.current
    val black = mode == ThemeMode.OLED || mode == ThemeMode.OLED_PLUS || (dark && oled)
    val plus = mode == ThemeMode.OLED_PLUS
    val target = remember(dark, accent, materialYou, black, plus, bleed, highContrast, colorblind, vytra, minimal, colorful) {
        // Alto contraste: sem transparência nem luz.
        buildPalette(ctx, dark, accent, materialYou, black, plus, bleed).let { if (vytra == null) it else it.vytraStyled(dark, if (highContrast) Glass.OFF else vytra) }.copy(flat = minimal, colorful = colorful && !highContrast).let { b ->
            // Alto contraste: textos de apoio quase na cor do texto e divisórias bem visíveis.
            if (!highContrast) b.copy(colorblind = colorblind) else b.copy(
                text = if (dark) Color.White else Color.Black,
                textSecondary = androidx.compose.ui.graphics.lerp(b.textSecondary, b.text, 0.6f),
                textTertiary = androidx.compose.ui.graphics.lerp(b.textTertiary, b.text, 0.5f),
                divider = androidx.compose.ui.graphics.lerp(b.divider, b.text, 0.35f),
                colorblind = colorblind,
            )
        }
    }
    // Troca de tema/cor animada.
    val spec = tween<Color>(350)
    val p = target.copy(
        accent = animateColorAsState(target.accent, spec, label = "accent").value,
        text = animateColorAsState(target.text, spec, label = "text").value,
        textSecondary = animateColorAsState(target.textSecondary, spec, label = "t2").value,
        textTertiary = animateColorAsState(target.textTertiary, spec, label = "t3").value,
        divider = animateColorAsState(target.divider, spec, label = "div").value,
        surfaceAlt = animateColorAsState(target.surfaceAlt, spec, label = "alt").value,
        background = animateColorAsState(target.background, spec, label = "bg").value,
    )
    val baseDensity = androidx.compose.ui.platform.LocalDensity.current
    // Texto maior (Acessibilidade): escala por cima da do sistema, só no texto.
    val density = remember(baseDensity, textScale) { androidx.compose.ui.unit.Density(baseDensity.density, baseDensity.fontScale * textScale) }
    CompositionLocalProvider(LocalPalette provides p, androidx.compose.ui.platform.LocalDensity provides density) {
        // Bleach: texto #16151B nos botões preenchidos com o lavanda #DAD8E5.
        val onAccent = if (dark && accent == Accent.BLEACH && !materialYou) Color(0xFF16151B) else null
        MaterialTheme(colorScheme = scheme(p, dark, onAccent), typography = remember(font, bold) { typography(font.family).let { if (bold) it.bolder() else it } }, shapes = if (p.edge != null) VytraShapes else MaterialTheme.shapes) {
            // Cor padrão dos textos e ícones (antes vinha do Scaffold).
            CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides p.text, content = content)
        }
    }
}

object AppTheme {
    /** No estilo colorido, cada lugar que pede as cores recebe uma: o hash da posição na tela não muda ao recompor. */
    val palette: Palette
        @Composable get() = LocalPalette.current.let { if (it.colorful) it.at((androidx.compose.runtime.currentCompositeKeyHash * -1640531527) ushr 16) else it }

    /** Para itens em fila (abas, barra de baixo): vizinhos nunca repetem a cor. */
    @Composable fun paletteAt(i: Int): Palette = LocalPalette.current.at(i)
}

/** Negrito (Acessibilidade): cada estilo um peso acima, até o Bold. */
private fun androidx.compose.material3.Typography.bolder(): androidx.compose.material3.Typography {
    fun androidx.compose.ui.text.TextStyle.up() = copy(fontWeight = androidx.compose.ui.text.font.FontWeight(((fontWeight?.weight ?: 400) + 200).coerceAtMost(800)))
    return copy(
        displayLarge = displayLarge.up(), displayMedium = displayMedium.up(), displaySmall = displaySmall.up(),
        headlineLarge = headlineLarge.up(), headlineMedium = headlineMedium.up(), headlineSmall = headlineSmall.up(),
        titleLarge = titleLarge.up(), titleMedium = titleMedium.up(), titleSmall = titleSmall.up(),
        bodyLarge = bodyLarge.up(), bodyMedium = bodyMedium.up(), bodySmall = bodySmall.up(),
        labelLarge = labelLarge.up(), labelMedium = labelMedium.up(), labelSmall = labelSmall.up(),
    )
}
