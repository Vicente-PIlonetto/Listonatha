package dev.viko.listaanimes.domain

/**
 * O que a conta pode usar de exclusivo (ícones de apoiador, CCL). Vem dos selos; a conta do desenvolvedor
 * tem tudo para poder testar, sem ganhar selo no perfil.
 */
object Perks {
    private val DEVELOPERS = setOf("vyktorcorher")

    fun of(selos: Set<Selo>, name: String?): Set<Selo> =
        if (name?.lowercase() in DEVELOPERS) Selo.entries.toSet() else if (name == null) emptySet() else selos
}
