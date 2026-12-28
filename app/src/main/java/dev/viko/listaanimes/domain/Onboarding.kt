package dev.viko.listaanimes.domain

/** Primeiros passos: só na primeira vez que o app é aberto, antes do login. */
object Onboarding {
    const val STEPS = 3

    /** Quem já entrou alguma vez neste aparelho não vê, mesmo vindo de uma versão sem os primeiros passos. */
    fun shouldShow(done: Boolean, loggedOut: Boolean, savedAccounts: Int): Boolean = !done && loggedOut && savedAccounts == 0

    fun step(saved: Int): Int = saved.coerceIn(0, STEPS - 1)
}
