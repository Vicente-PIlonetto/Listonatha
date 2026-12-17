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

/**
 * Lê a resposta de `GET /repos/{dono}/{repo}/releases`. Rascunhos nunca contam; pré-releases (versões de teste)
 * só com [prereleases] (contas com o selo tester).
 */
object ReleaseParser {
    /** null quando a resposta não é uma lista de releases (erro da API, limite de requisições, HTML...). */
    fun parseOrNull(json: String, prereleases: Boolean = false): List<ReleaseInfo>? {
        val arr = runCatching { Json.parseToJsonElement(json) as? JsonArray }.getOrNull() ?: return null
        return arr.mapNotNull { (it as? JsonObject)?.let { o -> release(o, prereleases) } }
    }

    fun parse(json: String, prereleases: Boolean = false): List<ReleaseInfo> = parseOrNull(json, prereleases).orEmpty()

    private fun release(o: JsonObject, prereleases: Boolean): ReleaseInfo? {
        val pre = o.bool("prerelease")
        if (o.bool("draft") || (pre && !prereleases)) return null
        val version = AppVersion.parse(o.str("tag_name") ?: return null) ?: return null
        val apk = runCatching { o["assets"]?.jsonArray }.getOrNull().orEmpty()
            .mapNotNull { it as? JsonObject }
            .firstOrNull { it.str("name")?.endsWith(".apk", ignoreCase = true) == true }
        return ReleaseInfo(
            version = version,
            notes = o.str("body").orEmpty(),
            apkUrl = apk?.str("browser_download_url"),
            apkSize = apk?.get("size")?.jsonPrimitive?.longOrNull,
            prerelease = pre,
        )
    }

    private fun JsonObject.str(k: String) = runCatching { this[k]?.jsonPrimitive?.contentOrNull }.getOrNull()
    private fun JsonObject.bool(k: String) = runCatching { this[k]?.jsonPrimitive?.booleanOrNull }.getOrNull() ?: false
}
