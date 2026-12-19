package dev.viko.listaanimes.domain

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Linha do tempo da abertura Shikai (Bleach), igual ao editor (Shikai.json + app.js: draw, at, background).
 * 72 quadros a 24 fps (3 s de movimento); depois fica no azul até o fim do áudio (~3,54 s).
 * Índices começam em zero.
 */
object ShikaiTimeline {
    const val FPS = 24
    const val FRAMES = 72
    const val MOTION_MS = 3000L
    /** Fim do áudio original (shikai_Original.m4a) é ~3,54 s; o azul segura um pouco mais para o nome ser lido. */
    const val END_MS = 4100L
    /** O nome "Listonatha" aparece sobre o azul a partir daqui, em [NAME_FADE_MS]. */
    const val NAME_MS = 2960L
    const val NAME_FADE_MS = 260L

    /** Opacidade do nome no fim (0–1). */
    fun nameAlpha(ms: Long): Float = ((ms - NAME_MS).toFloat() / NAME_FADE_MS).coerceIn(0f, 1f)
    /** Último quadro em que a energia é desenhada com o recorte claro; dali em diante o impacto cobre a tela. */
    const val COVER_FRAME = 68
    const val BLUE = 0xFF007BFF.toInt()
    /** Centro da logo: 21,6% da altura. */
    const val LOGO_Y = 0.216f
    /** "motion" e "shine" do Shikai.json (75 e 86%). */
    const val MOTION = 0.75f
    const val SHINE = 0.86f

    // Grade das folhas.
    const val CHAR_COLS = 6
    const val CHAR_CELL = 267
    const val FX_COLS = 4
    const val FX_CELL = 512
    const val FX_SHEETS = 6

    /** Quadro (0–71) no instante [ms] desde o começo. */
    fun frameAt(ms: Long): Int = floor(ms.coerceAtLeast(0) * FPS / 1000.0).toInt().coerceIn(0, FRAMES - 1)

    /** Pose do personagem (0–35): muda a cada 2 quadros (12 fps). */
    fun pose(n: Int) = n / 2

    /** Folha de energia (1–6): muda a cada 12 quadros (0,5 s). */
    fun sheet(n: Int) = 1 + n / 12

    /** Célula da folha de energia (0–11), lida por linhas. */
    fun cell(n: Int) = n % 12

    /** O impacto já cobre a tela: o personagem some de 64 a 68. */
    fun cover(n: Int): Float = ((n - 64) / 4f).coerceIn(0f, 1f)

    /** Respiração da logo (0–1), máxima no meio da animação. */
    fun pulse(n: Int): Float = sin(PI * ((n - 12) / 48.0).coerceIn(0.0, 1.0)).pow(2).toFloat()

    /** Valores de uma camada num quadro: deslocamento X/Y em % do menor lado, escala e opacidade em %, giro em graus. */
    data class Key(val x: Float, val y: Float, val s: Float, val a: Float, val o: Float)

    /** Camada 0 do Shikai.json: o personagem (74% já inclui a redução). */
    val CHARACTER: Map<Int, Key> = mapOf(0 to Key(0f, 0f, 74f, 0f, 100f))

    /** Camada 1 do Shikai.json: a energia. */
    val ENERGY: Map<Int, Key> = mapOf(
        0 to Key(0f, 0f, 82.22f, 0f, 100f),
        15 to Key(0f, 0f, 82.22f, 0f, 100f),
        18 to Key(8.222f, -18.9106f, 51.7986f, 45f, 100f),
        21 to Key(5.7554f, -13.9774f, 49.332f, 71f, 100f),
        25 to Key(5.7554f, -13.9774f, 49.332f, 71f, 100f),
        27 to Key(7.3998f, -18.0884f, 50.1542f, 54f, 100f),
        36 to Key(7.3998f, -18.0884f, 50.1542f, 54f, 100f),
        37 to Key(17.2662f, -14.7996f, 51.7986f, 0f, 100f),
        39 to Key(8.222f, -11.5108f, 49.332f, 0f, 100f),
        40 to Key(-6.5776f, -15.6218f, 45.221f, 0f, 100f),
        43 to Key(-7.3998f, -10.6886f, 43.5766f, 0f, 100f),
        45 to Key(-4.111f, -2.4666f, 53.443f, 0f, 100f),
        47 to Key(0f, 0f, 65.776f, 0f, 100f),
        48 to Key(0f, 0f, 67.4204f, 0f, 100f),
        59 to Key(0f, 0f, 107f, 0f, 100f),
        64 to Key(0f, 0f, 113f, 0f, 100f),
        69 to Key(0f, 0f, 135f, 0f, 100f),
    )

    /** Interpolação linear entre as chaves (at() do editor). Antes da primeira / depois da última, segura. */
    fun at(keys: Map<Int, Key>, n: Int): Key {
        val ks = keys.keys.sorted()
        val next = ks.firstOrNull { it >= n } ?: ks.last()
        val prev = ks.lastOrNull { it <= n } ?: ks.first()
        val a = keys.getValue(prev)
        val b = keys.getValue(next)
        if (next == prev) return a
        val t = (n - prev).toFloat() / (next - prev)
        fun l(u: Float, v: Float) = u + (v - u) * t
        return Key(l(a.x, b.x), l(a.y, b.y), l(a.s, b.s), l(a.a, b.a), l(a.o, b.o))
    }

    /** Lado (px) da imagem de uma camada; a energia cresce até o maior lado da tela no impacto. */
    fun size(k: Key, energy: Boolean, n: Int, w: Float, h: Float): Float {
        val m = min(w, h)
        val c = if (energy) cover(n) else 0f
        return Math.round((m + c * (max(w, h) - m)) * k.s / 100f).toFloat()
    }

    /** Opacidade (0–1) de uma camada: o personagem some enquanto o impacto cobre a tela. */
    fun alpha(k: Key, energy: Boolean, n: Int): Float =
        k.o / 100f * (if (energy) 1f else 1f - cover(n) * at(ENERGY, n).o / 100f)

    /** Folhas de energia que precisam estar na memória no quadro [n]: a atual e a seguinte. */
    fun neededSheets(n: Int): Set<Int> = setOf(sheet(n), (sheet(n) + 1).coerceAtMost(FX_SHEETS))
}
