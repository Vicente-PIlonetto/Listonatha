package dev.viko.listaanimes.domain

import kotlin.math.PI
import kotlin.math.sin

/**
 * Abertura rara com a Mimi cantando. A música é um arquivo privado ([MUSIC]), fora do repositório;
 * nos builds sem ele, ou com o som desligado, fica a versão curta, com a melodia gerada aqui.
 */
object Lalala {
    /** Uma chance em 10.000 (0,01%) a cada abertura. */
    const val ODDS = 10_000
    private const val ALWAYS = "ratoaquatico"

    const val MUSIC = "secret/lalala.ogg"

    enum class Part { LA, PI, END }
    /** [pose]: 0 ou 1, qual das duas poses da parte. */
    data class Step(val part: Part, val pose: Int)

    /** Medidas no áudio: a primeira sílaba e o espaço entre elas. */
    private const val FIRST_MS = 140f
    const val SYLLABLE_MS = 150f
    private val PI_SYLLABLES = listOf(31..43, 95..107)
    private const val LONG_NOTE = 112

    fun syllable(ms: Float): Int = ((ms - FIRST_MS) / SYLLABLE_MS).toInt().coerceAtLeast(0)

    /** Passo da dança em [ms] da música: balança a cada duas sílabas no "la" e pula a cada uma no "pi". */
    fun step(ms: Float): Step {
        val n = syllable(ms)
        val pi = PI_SYLLABLES.firstOrNull { n in it }
        return when {
            n >= LONG_NOTE -> Step(Part.END, 0)
            pi != null -> Step(Part.PI, (n - pi.first) % 2)
            else -> Step(Part.LA, n / 2 % 2)
        }
    }

    fun isAlways(name: String?): Boolean = name?.lowercase() == ALWAYS
    /** [saved] é o que ficou guardado da última vez; sem isso, vale o nome da conta conectada. */
    fun always(saved: Boolean?, account: String?): Boolean = saved ?: isAlways(account)
    fun plays(always: Boolean, roll: Int): Boolean = always || roll == 0

    data class Note(val word: String, val startMs: Int, val ms: Int, val hz: Double) { val pi get() = word == "PI" }

    /** Quatro "la" balançando e quatro "pi" agudos e curtos, duas vezes. */
    val notes: List<Note> = buildList {
        var at = 120
        listOf(listOf(523.25, 587.33, 659.25, 587.33), listOf(587.33, 659.25, 783.99, 659.25)).forEach { la ->
            la.forEach { add(Note("LA", at, 190, it)); at += 210 }
            repeat(4) { i -> add(Note("PI", at, 95, if (i % 2 == 0) 1567.98 else 1318.51)); at += 140 }
            at += 60
        }
    }
    val totalMs: Int = notes.last().let { it.startMs + it.ms } + 300

    /** Som em 16 bits, mono. "La" é macio e com vibrato; "pi" é um apito. */
    fun pcm(rate: Int): ShortArray {
        val out = ShortArray((rate.toLong() * totalMs / 1000).toInt())
        notes.forEach { n ->
            val from = (rate.toLong() * n.startMs / 1000).toInt()
            val len = (rate.toLong() * n.ms / 1000).toInt()
            for (i in 0 until len) {
                val s = i.toDouble() / rate
                val x = i.toDouble() / len
                // Entra e sai suave, para não estalar.
                val env = minOf(1.0, x / 0.08, (1 - x) / 0.25)
                val phase = 2 * PI * n.hz * s
                val v = if (n.pi) sin(phase) * 0.8 + sin(phase * 2) * 0.2
                else sin(phase + 0.25 * sin(2 * PI * 6 * s)) * 0.7 + sin(phase * 2) * 0.2 + sin(phase * 3) * 0.1
                out[from + i] = (v * env * 14_000).toInt().toShort()
            }
        }
        return out
    }
}
