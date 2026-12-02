package dev.viko.listaanimes.domain

import kotlin.math.ceil

/**
 * Arranjo do widget "Assistindo" para o espaço que o lançador dá (em dp): quantas obras, em quantas fileiras,
 * e o tamanho de cada capa (formato de capa, altura/largura entre 1,25 e 1,6).
 */
object WidgetLayout {
    data class Grid(val count: Int, val rows: Int, val cols: Int, val coverW: Float, val coverH: Float)

    const val MAX = 6
    private const val GAP = 6f
    private const val MIN_RATIO = 1.25f
    private const val MAX_RATIO = 1.6f
    private const val GOOD_W = 105f

    /** [below] = altura do que fica embaixo de cada capa (nome, episódios, +1). */
    fun pick(n: Int, width: Float, height: Float, below: Float, minCoverW: Float = 56f): Grid? {
        if (n <= 0) return null
        val all = (minOf(n, MAX) downTo 1).flatMap { k -> (1..k).mapNotNull { rows -> grid(k, rows, width, height, below) } }
        val ok = all.filter { it.coverW >= minCoverW }.ifEmpty { all }
        // O que cobre mais área com capas (preenche o widget); empate fica com mais obras.
        // Capa acima de [GOOD_W] já está boa: crescer mais não vale tirar outra obra do widget.
        return ok.maxWithOrNull(compareBy<Grid> { it.count * minOf(it.coverW, GOOD_W) * minOf(it.coverH, GOOD_W * MAX_RATIO) }.thenBy { it.count })
    }

    private fun grid(k: Int, rows: Int, width: Float, height: Float, below: Float): Grid? {
        val cols = ceil(k / rows.toFloat()).toInt()
        if ((rows - 1) * cols >= k) return null // fileira vazia
        val cw = width / cols - GAP
        val hMax = height / rows - below
        if (cw <= 0 || hMax <= 0) return null
        return if (hMax >= cw * MIN_RATIO) Grid(k, rows, cols, cw, minOf(hMax, cw * MAX_RATIO))
        else Grid(k, rows, cols, hMax / MIN_RATIO, hMax)
    }
}
