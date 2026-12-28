package dev.viko.listaanimes.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * A ordem aqui é a ordem em que os selos aparecem no perfil. [special]: selo único, desenhado cheio (não só contornado).
 * [visible] = false: não aparece no perfil, só libera algo (ex.: testers recebem as versões de teste).
 */
enum class Selo(val key: String, val special: Boolean = false, val visible: Boolean = true) {
    /** Desenvolvedor: tem todos os exclusivos para poder testar. */
    DEV("dev", special = true),
    APOIADOR_1("apoiador_1", special = true),
    APOIADOR_2("apoiador_2", special = true),
    /** Os 10 primeiros apoiadores (na ordem em que apoiaram). */
    EARLY_SUPPORTER("early_supporter", special = true),
    APOIADOR("apoiador"),
    EARLY_ADOPTER("early_adopter"),
    /** Todas as conquistas no nível máximo: o app dá sozinho, no perfil de quem conseguiu. */
    PLATINA("platina"),
    /** Recebe as versões de teste (pré-releases) pelo atualizador do app. */
    TESTER("tester", visible = false),
}

/** Selos por nome de usuário do AniList (sem diferenciar maiúsculas), lidos do selos.json do repositório. */
class Selos private constructor(private val byName: Map<String, Set<Selo>>) {
    fun of(name: String?): Set<Selo> = name?.let { byName[it.lowercase()] }.orEmpty()

    companion object {
        val EMPTY = Selos(emptyMap())

        /** Chaves desconhecidas são ignoradas; JSON inválido vira lista vazia. */
        fun parse(json: String): Selos = parseOrNull(json) ?: EMPTY

        /** null quando o texto não é um objeto JSON (ex.: página de erro); serve para não trocar a cópia boa. */
        fun parseOrNull(json: String): Selos? = runCatching {
            val root = Json.parseToJsonElement(json) as? JsonObject ?: return null
            val map = mutableMapOf<String, MutableSet<Selo>>()
            Selo.entries.forEach { selo ->
                (root[selo.key] as? JsonArray)?.forEach { el ->
                    (el as? JsonPrimitive)?.takeIf { it.isString }?.content?.lowercase()?.let { map.getOrPut(it) { mutableSetOf() } += selo }
                }
            }
            Selos(map)
        }.getOrNull()
    }
}
