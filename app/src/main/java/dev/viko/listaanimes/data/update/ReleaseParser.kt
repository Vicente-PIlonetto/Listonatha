package dev.viko.listaanimes.data.update

import dev.viko.listaanimes.domain.AppVersion
import dev.viko.listaanimes.domain.ReleaseInfo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** Lê a resposta de `GET /repos/{dono}/{repo}/releases`. Só releases publicadas (sem rascunho e sem pré-release) contam. */
object ReleaseParser {
    /** null quando a resposta não é uma lista de releases (erro da API, limite de requisições, HTML...). */
    fun parseOrNull(json: String): List<ReleaseInfo>? {
        val arr = runCatching { Json.parseToJsonElement(json) as? JsonArray }.getOrNull() ?: return null
        return arr.mapNotNull { (it as? JsonObject)?.let(::release) }
    }

    fun parse(json: String): List<ReleaseInfo> = parseOrNull(json).orEmpty()

    private fun release(o: JsonObject): ReleaseInfo? {
        if (o.bool("draft") || o.bool("prerelease")) return null
        val version = AppVersion.parse(o.str("tag_name") ?: return null) ?: return null
        val apk = runCatching { o["assets"]?.jsonArray }.getOrNull().orEmpty()
            .mapNotNull { it as? JsonObject }
            .firstOrNull { it.str("name")?.endsWith(".apk", ignoreCase = true) == true }
        return ReleaseInfo(
            version = version,
            notes = o.str("body").orEmpty(),
            apkUrl = apk?.str("browser_download_url"),
            apkSize = apk?.get("size")?.jsonPrimitive?.longOrNull,
        )
    }

    private fun JsonObject.str(k: String) = runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull()
    private fun JsonObject.bool(k: String) = runCatching { this[k]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: false
}
