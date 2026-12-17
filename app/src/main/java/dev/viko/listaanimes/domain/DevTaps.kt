package dev.viko.listaanimes.domain

/**
 * Toques na versão (tela Sobre) para liberar as ferramentas de teste, como as opções do desenvolvedor do Android:
 * [NEEDED] toques seguidos, com aviso de quantos faltam a partir do [HINT_FROM]º. Um intervalo maior que [GAP_MS] recomeça a conta.
 */
object DevTaps {
    const val NEEDED = 7
    const val HINT_FROM = 3
    const val GAP_MS = 2_000L

    data class State(val count: Int = 0, val lastAt: Long = 0)

    sealed interface Result {
        data object Nothing : Result
        data class Remaining(val left: Int) : Result
        data object Enabled : Result
        data object AlreadyOn : Result
    }

    fun tap(s: State, now: Long, alreadyOn: Boolean): Pair<State, Result> {
        if (alreadyOn) return State() to Result.AlreadyOn
        val count = if (s.count > 0 && now - s.lastAt > GAP_MS) 1 else s.count + 1
        return when {
            count >= NEEDED -> State() to Result.Enabled
            count >= HINT_FROM -> State(count, now) to Result.Remaining(NEEDED - count)
            else -> State(count, now) to Result.Nothing
        }
    }
}
