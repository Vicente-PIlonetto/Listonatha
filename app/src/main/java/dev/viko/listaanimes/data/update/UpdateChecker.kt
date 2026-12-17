package dev.viko.listaanimes.data.update

import dev.viko.listaanimes.domain.AppVersion
import dev.viko.listaanimes.domain.UpdateDecision
import dev.viko.listaanimes.domain.UpdatePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Onde fica a última lista de releases baixada (JSON cru) e quando foi buscada. */
interface UpdateCache {
    suspend fun read(): Pair<String, Long>?
    suspend fun write(json: String, at: Long)
}

/**
 * Procura versões novas nas releases do GitHub. Guarda a lista (não a decisão): a decisão é sempre
 * recalculada contra a versão instalada, então atualizar por fora nunca deixa o app travado.
 */
class UpdateChecker(
    private val cache: UpdateCache,
    private val fetch: suspend () -> String,
    private val installed: AppVersion,
    private val now: () -> Long,
    /** A conta tem o selo tester: recebe também as versões de teste (pré-releases). */
    private val tester: suspend () -> Boolean = { false },
) {
    private val _decision = MutableStateFlow<UpdateDecision>(UpdateDecision.UpToDate)
    val decision: StateFlow<UpdateDecision> = _decision
    private val mutex = Mutex()

    /** A última busca no GitHub falhou (sem internet, limite da API...). */
    var lastCheckFailed = false
        private set

    suspend fun check(force: Boolean = false): UpdateDecision = mutex.withLock {
        val cached = cache.read()
        var json = cached?.first
        var fresh = false
        suspend fun tryFetch() {
            val got = runCatching { fetch() }.getOrNull()?.takeIf { ReleaseParser.parseOrNull(it) != null }
            lastCheckFailed = got == null
            if (got != null) { cache.write(got, now()); json = got; fresh = true }
        }
        if (force || cached == null || now() - cached.second >= INTERVAL_SEC) tryFetch()
        val pre = runCatching { tester() }.getOrDefault(false)
        var d = json?.let { UpdatePolicy.decide(installed, ReleaseParser.parse(it, pre)) } ?: UpdateDecision.UpToDate
        // Só bloqueia com o GitHub alcançável agora: sem internet não haveria como baixar (vira aviso adiável).
        if (d is UpdateDecision.Required && !fresh) {
            tryFetch()
            d = json?.let { UpdatePolicy.decide(installed, ReleaseParser.parse(it, pre)) } ?: UpdateDecision.UpToDate
            if (!fresh && d is UpdateDecision.Required) d = UpdateDecision.Optional(d.latest, d.behind)
        }
        _decision.value = d
        d
    }

    companion object {
        const val INTERVAL_SEC = 6 * 3600L
        const val RELEASES_URL = "https://api.github.com/repos/Vicente-PIlonetto/Listonatha/releases?per_page=20"
    }
}

/** Busca a lista de releases na API do GitHub (sem login: 60 requisições por hora por IP, sobra muito). */
suspend fun fetchReleases(): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    (java.net.URL(UpdateChecker.RELEASES_URL).openConnection() as java.net.HttpURLConnection).run {
        connectTimeout = 10_000; readTimeout = 10_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Listonatha")
        try {
            if (responseCode != 200) throw java.io.IOException("HTTP $responseCode")
            inputStream.bufferedReader().use { it.readText() }
        } finally { disconnect() }
    }
}
