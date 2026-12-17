package dev.viko.listaanimes.domain

/** Cor da chaminha de sequência, que muda com os dias seguidos (como a do Duolingo). */
enum class FlameTier(val minDays: Int, val color: Long, val glow: Long) {
    OFF(0, 0xFF8A857D, 0xFF5A5752),
    SPARK(1, 0xFFFFA43A, 0xFFFF6A00),
    WARM(3, 0xFFFF7A1A, 0xFFE8380D),
    HOT(7, 0xFFFF4A3D, 0xFFB8122E),
    BLAZE(30, 0xFFC35CFF, 0xFF6A1FD1),
    LEGEND(100, 0xFF4FC3FF, 0xFF1E5BFF);

    companion object {
        fun of(days: Int): FlameTier = entries.last { days >= it.minDays }
    }
}
