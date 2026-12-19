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
 * Busca esperta dos conectores: antes de abrir o site, testa os nomes de [Connectors.candidates] na própria
 * busca dele e abre o primeiro que acha a obra. Cliente separado do AniList (nunca leva o token).
 * Se o site não responder (fora do ar, bloqueia o app), abre o primeiro nome, como antes.
 */
object ConnectorSearch {
    private val http = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS).readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true).build()

    /** Nome que funcionou por conector + obra, nesta sessão. */
    private val found = HashMap<String, String>()
    private val baselines = HashMap<String, Map<String, String>>()

    /** Nome a usar no site; null = nenhum achou (quem chama abre o primeiro). */
    suspend fun bestQuery(c: Connector, mediaId: Int, candidates: List<String>): String? = withContext(Dispatchers.IO) {
        val key = "${c.template}#$mediaId"
        found[key]?.let { return@withContext it }
        withTimeoutOrNull(15_000) {
            val host = Connectors.host(c.template)
            val baseline = baselines[c.template] ?: fetch(c.url("zqxjvk wpfhq"))?.let { Connectors.links(it, host) }?.also { baselines[c.template] = it }
                ?: return@withTimeoutOrNull null
            candidates.firstOrNull { q -> fetch(c.url(q))?.let { Connectors.hasResults(it, baseline, host, q) } == true }
        }?.also { found[key] = it }
    }

    private fun fetch(url: String): String? = runCatching {
        val req = Request.Builder().url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36")
            .header("Accept", "text/html").build()
        http.newCall(req).execute().use { r -> if (r.isSuccessful) r.body?.string()?.take(2_000_000) else null }
    }.getOrNull()
}
