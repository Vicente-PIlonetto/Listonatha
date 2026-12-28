package dev.viko.listaanimes.domain

/** Filtro de três estados por valor (gênero, tag): precisa ter, não pode ter ou tanto faz. */
data class TriFilter(val include: Set<String> = emptySet(), val exclude: Set<String> = emptySet()) {
    val active get() = include.isNotEmpty() || exclude.isNotEmpty()

    /** Cada toque avança: incluir, excluir, desligar. */
    fun tap(value: String): TriFilter = when (value) {
        in include -> TriFilter(include - value, exclude + value)
        in exclude -> TriFilter(include, exclude - value)
        else -> TriFilter(include + value, exclude)
    }

    /** Tem todos os incluídos e nenhum dos excluídos. */
    fun accepts(values: Collection<String>): Boolean = values.containsAll(include) && values.none { it in exclude }
}
