package dev.viko.listaanimes.domain.score

/**
 * Formato de nota da conta do AniList diferente do usado no app: em vez de trocar sozinho (Letras, 0–7 e 7 carinhas
 * só existem aqui e se perderiam), o app pergunta uma vez por formato.
 */
object ScoreFormatOffer {
    /** O que oferecer, ou null. [answered] = formato da conta sobre o qual a pessoa já decidiu. */
    fun offer(account: ScoreSystem?, app: ScoreSystem, answered: ScoreSystem?): ScoreSystem? =
        account?.takeIf { it != app && it != answered }
}
