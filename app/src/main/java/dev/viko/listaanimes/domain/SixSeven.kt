package dev.viko.listaanimes.domain

/**
 * Easter egg do "6 7": numa obra com nota média 67% no AniList, tocar na nota 6 ou 7 vezes seguidas
 * solta a piada. Toques com mais de [GAP_MS] de intervalo recomeçam a contagem.
 */
object SixSeven {
    const val SCORE = 67
    const val TAPS = 6
    const val GAP_MS = 1_500L

    fun isTarget(averageScore: Int?): Boolean = averageScore == SCORE

    /** Conta os toques; [tap] devolve true no toque que solta a piada (o 6º; o 7º não repete). */
    class Counter {
        private var count = 0
        private var last = Long.MIN_VALUE

        fun tap(now: Long): Boolean {
            count = if (last != Long.MIN_VALUE && now - last <= GAP_MS) count + 1 else 1
            last = now
            return count == TAPS
        }
    }
}
