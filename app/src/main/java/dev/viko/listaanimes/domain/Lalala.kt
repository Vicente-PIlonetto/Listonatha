package dev.viko.listaanimes.domain

import kotlin.math.PI
import kotlin.math.sin

/** Abertura rara com a Mimi cantando. Melodia e som são gerados aqui, sem arquivo de áudio. */
object Lalala {
    /** Uma chance em 10.000 (0,01%) a cada abertura. */
    const val ODDS = 10_000
    private const val ALWAYS = "ratoaquatico"

    fun isAlways(name: String?): Boolean = name?.lowercase() == ALWAYS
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
