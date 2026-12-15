package dev.viko.listaanimes.domain

/**
 * Quando a Mimi aparece como easter egg: sorteio de 20% por tela, decidido uma vez por sessão
 * (não pisca ao recompor). Depois de assustada ela foge e não volta naquela tela até o app reabrir.
 */
class MimiRules(private val random: () -> Double = Math::random) {
    private val decided = mutableMapOf<String, Boolean>()

    @Synchronized
    /** [enabled] = "Mimi pela interface" ligada nas configurações. */
    fun shouldAppear(screenKey: String, enabled: Boolean = true): Boolean = enabled && decided.getOrPut(screenKey) { random() < CHANCE }

    @Synchronized
    fun ranAway(screenKey: String) { decided[screenKey] = false }

    companion object {
        const val CHANCE = 0.20
        /** Uma por processo, como a animação de abertura. */
        val session = MimiRules()
    }
}
