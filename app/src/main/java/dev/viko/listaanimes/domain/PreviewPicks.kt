package dev.viko.listaanimes.domain

/** Obras da pessoa para as prévias das configurações. */
object PreviewPicks {
    /** Três obras sem conteúdo adulto, com nota primeiro, para a prévia mostrar a nota também. */
    fun <T> titles(all: List<T>, media: (T) -> Media?, status: (T) -> ListStatus, score: (T) -> Int): List<T> =
        all.filter { e -> media(e)?.let { !it.isAdult && (it.coverMedium ?: it.coverLarge) != null } == true }
            .sortedWith(compareByDescending<T> { score(it) > 0 }.thenByDescending { status(it) == ListStatus.CURRENT }).take(3)

    /** Uma obra com três títulos diferentes, de preferência curtos. */
    fun example(all: List<Media>): Media? = all.filter { !it.isAdult && it.titleRomaji != null && it.titleEnglish != null && it.titleNative != null }
        .filter { !it.titleRomaji.equals(it.titleEnglish, ignoreCase = true) && it.titleRomaji != it.titleNative }
        .minByOrNull { maxOf(it.titleRomaji!!.length, it.titleEnglish!!.length) }
}
