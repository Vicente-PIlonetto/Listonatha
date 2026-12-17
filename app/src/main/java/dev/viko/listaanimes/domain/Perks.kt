package dev.viko.listaanimes.domain

/**
 * O que a conta pode usar de exclusivo (ícones de apoiador, CCL). Vem dos selos; a conta do desenvolvedor
 * tem tudo para poder testar, sem ganhar selo no perfil.
 */
object Perks {
    private val DEVELOPERS = setOf("vyktorcorher")

    /** O selo "dev" (selos.json) libera tudo; o nome fixo garante o mesmo antes de o selos.json carregar. */
    fun of(selos: Set<Selo>, name: String?): Set<Selo> = when {
        name == null -> emptySet()
        Selo.DEV in selos || name.lowercase() in DEVELOPERS -> Selo.entries.toSet()
        else -> selos
    }
}
