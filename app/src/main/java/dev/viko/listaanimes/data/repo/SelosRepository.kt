package dev.viko.listaanimes.data.repo

import dev.viko.listaanimes.data.settings.SettingsRepository
import dev.viko.listaanimes.domain.Selos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** Selos de apoiador e early adopter, mantidos no selos.json da main do repositório. */
class SelosRepository(private val settings: SettingsRepository) {
    val selos: Flow<Selos> = settings.selosJson.map { it?.let(Selos::parse) ?: Selos.EMPTY }

    /** Selos do usuário cujo nome vem de [name]. */
    fun selosOf(name: Flow<String?>): Flow<Set<dev.viko.listaanimes.domain.Selo>> =
        kotlinx.coroutines.flow.combine(selos, name) { s, n -> s.of(n) }

    /** Baixa no máximo uma vez por hora (quem entra na lista vê o selo no mesmo dia); sem rede ou com erro, fica a última cópia. */
    suspend fun refreshIfStale(now: Long = System.currentTimeMillis(), force: Boolean = false) {
        if (!force && now - settings.selosFetchedAt() < REFRESH_MS) return
        val text = runCatching {
            withContext(Dispatchers.IO) {
                (URL(URL_SELOS).openConnection() as HttpURLConnection).run {
                    connectTimeout = 10_000; readTimeout = 10_000
                    try { if (responseCode == 200) inputStream.bufferedReader().use { it.readText() } else null } finally { disconnect() }
                }
            }
        }.getOrNull() ?: return
        // Só guarda se for um selos.json válido; senão mantém a cópia anterior e tenta de novo depois.
        if (Selos.parseOrNull(text) == null) return
        settings.setSelos(text, now)
    }

    companion object {
        const val URL_SELOS = "https://raw.githubusercontent.com/Vicente-PIlonetto/Listonatha/main/selos.json"
        private const val REFRESH_MS = 60L * 60 * 1000
    }
}
