package dev.viko.listaanimes.data.api

import dev.viko.listaanimes.domain.Connector
import dev.viko.listaanimes.domain.Connectors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Busca esperta dos conectores: antes de abrir o site, testa os nomes de [Connectors.candidates] no endereço
 * cadastrado e abre o primeiro que acha a obra. Se esse endereço não serve (página que não existe, 404),
 * tenta as buscas comuns do mesmo site ([Connectors.fallbacks]). Cliente separado do AniList (nunca leva o token).
 */
object ConnectorSearch {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true).build()

    private const val NOTHING = "zqxjvk wpfhq"

    /** Endereço que funcionou por conector + obra, nesta sessão. */
    private val found = HashMap<String, Result>()

    data class Result(val url: String, val query: String)

    private class Page(val ok: Boolean, val code: Int, val html: String)

    /**
     * Endereço a abrir. Achou: o que achou a obra. Não achou mas o site tem uma busca que funciona: essa busca com
     * o primeiro nome (melhor que um 404). null = o site não respondeu (quem chama abre o endereço cadastrado).
     */
    suspend fun best(c: Connector, mediaId: Int, names: List<String>): Result? = withContext(Dispatchers.IO) {
        val key = "${c.template}#$mediaId"
        found[key]?.let { return@withContext it }
        var usable: Result? = null
        val hit = withTimeoutOrNull(20_000) {
            for (tpl in listOf(c.template) + Connectors.fallbacks(c.template)) {
                val host = Connectors.host(tpl)
                val none = fetch(Connectors.fill(tpl, NOTHING)) ?: continue
                if (Connectors.usesSlug(tpl)) {
                    // Página da obra: a que não existe dá erro; a certa abre.
                    if (none.ok) continue
                    for (q in names) { val u = Connectors.fill(tpl, q); if (fetch(u)?.ok == true) return@withTimeoutOrNull Result(u, q) }
                } else {
                    if (!none.ok) continue
                    if (usable == null) usable = Result(Connectors.fill(tpl, names.first()), names.first())
                    val baseline = Connectors.links(none.html, host)
                    for (q in names) {
                        val u = Connectors.fill(tpl, q)
                        if (fetch(u)?.let { it.ok && Connectors.hasResults(it.html, baseline, host, q) } == true) return@withTimeoutOrNull Result(u, q)
                    }
                }
            }
            null
        }
        hit?.also { found[key] = it } ?: usable
    }

    private fun fetch(url: String): Page? = runCatching {
        val req = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
            .header("Accept", "text/html").build()
        http.newCall(req).execute().use { r -> Page(r.isSuccessful, r.code, if (r.isSuccessful) r.body?.string()?.take(2_000_000).orEmpty() else "") }
    }.getOrNull()
}
