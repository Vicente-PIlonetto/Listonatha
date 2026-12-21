package dev.viko.listaanimes.domain

/**
 * Agrupa os créditos de uma pessoa da staff (#64).
 * Produção: por função, sem o detalhe entre parênteses ("Key Animation (ep 3)" fica em "Key Animation");
 * a mesma obra aparece uma vez por função, e as funções com mais obras vêm primeiro.
 * Vozes: por personagem, com as obras em que ela dubla aquele personagem.
 */
object StaffRoles {
    fun baseRole(role: String?): String = role.orEmpty().substringBefore(" (").trim().ifEmpty { "?" }

    fun <M> byRole(credits: List<Pair<M, String?>>, id: (M) -> Int): List<Pair<String, List<M>>> {
        val groups = LinkedHashMap<String, MutableList<M>>()
        credits.forEach { (m, role) ->
            val g = groups.getOrPut(baseRole(role)) { mutableListOf() }
            if (g.none { id(it) == id(m) }) g += m
        }
        // Estável: empates mantêm a ordem em que a função apareceu primeiro.
        return groups.entries.sortedByDescending { it.value.size }.map { it.key to it.value.toList() }
    }

    data class VoiceRole<C, M>(val character: C, val media: List<M>)

    fun <C, M> byCharacter(credits: List<Pair<M, List<C>>>, characterId: (C) -> Int, mediaId: (M) -> Int): List<VoiceRole<C, M>> {
        val order = LinkedHashMap<Int, Pair<C, MutableList<M>>>()
        credits.forEach { (m, chars) ->
            chars.forEach { c ->
                val g = order.getOrPut(characterId(c)) { c to mutableListOf() }
                if (g.second.none { mediaId(it) == mediaId(m) }) g.second += m
            }
        }
        return order.values.map { VoiceRole(it.first, it.second.toList()) }
    }
}
