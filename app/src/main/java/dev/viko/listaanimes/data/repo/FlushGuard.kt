package dev.viko.listaanimes.data.repo

/**
 * Antes de enviar a fila, confere que o token atual é da conta dona da fila (a ativa).
 * Logo depois de um login, o token já é da conta nova mas a fila ainda é da anterior até a sincronização trocar.
 * A conferência custa uma consulta e vale enquanto o token não mudar.
 */
class FlushGuard(
    private val token: () -> String?,
    private val ownerOfToken: suspend () -> Int?,
    private val activeAccount: suspend () -> Int?,
) {
    @Volatile private var verified: String? = null

    suspend fun mayFlush(): Boolean {
        val t = token() ?: return false
        if (t == verified) return true
        val owner = runCatching { ownerOfToken() }.getOrNull() ?: return false
        if (owner != activeAccount()) return false
        verified = t
        return true
    }

    /** Começa um envio: devolve o token conferido (o envio usa só ele), ou null se não pode enviar. */
    suspend fun begin(): String? {
        val t = token() ?: return null
        return if (mayFlush() && token() == t) t else null
    }

    /** O token ainda é o do começo do envio (ninguém trocou de conta no meio). */
    fun stillCurrent(captured: String): Boolean = token() == captured

    /** A sincronização já descobriu de quem é [token] e trocou os dados para essa conta. */
    fun markVerified(token: String?) { verified = token }
}
