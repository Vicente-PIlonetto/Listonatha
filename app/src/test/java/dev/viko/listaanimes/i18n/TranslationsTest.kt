package dev.viko.listaanimes.i18n

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Todo texto fixo passado a t("...") no código tem tradução em todos os idiomas. */
class TranslationsTest {
    private val langs = listOf("en", "es", "fr", "de", "it", "ja", "ru", "zh-CN")
    private val call = Regex("""\bt\(\s*"((?:[^"\\$]|\\.)*)"\s*[,)]""")

    private fun unescape(s: String) = s.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\")

    private fun keysInCode(): Set<String> =
        File("src/main/java").walkTopDown().filter { it.extension == "kt" }
            .flatMap { f -> call.findAll(f.readText()).map { unescape(it.groupValues[1]) } }
            .toSet()

    @Test fun everyKeyTranslatedInEveryLanguage() {
        val keys = keysInCode()
        assertTrue("nenhuma chave encontrada (diretório errado?)", keys.size > 100)
        val missing = langs.flatMap { lang ->
            val json = Json.parseToJsonElement(File("src/main/assets/i18n/$lang.json").readText()) as JsonObject
            (keys - json.keys).map { "$lang: $it" }
        }
        assertTrue("Sem tradução (${missing.size}):\n" + missing.take(40).joinToString("\n"), missing.isEmpty())
    }
}
