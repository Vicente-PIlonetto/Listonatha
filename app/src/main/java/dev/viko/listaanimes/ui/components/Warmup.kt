package dev.viko.listaanimes.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Aquecimento na abertura: enquanto a intro está na tela, as abas são montadas uma vez por baixo dela
 * (carrega os dados e deixa o código das telas pronto). Sem isso, a primeira troca de aba engasgava.
 */
object Warmup {
    /** A intro está na tela (o AppRoot só aquece nesse período). */
    var active by mutableStateOf(false)
    val done = MutableStateFlow(false)

    /** A intro espera o aquecimento antes de começar a se mexer, no máximo [maxMs]. */
    suspend fun await(maxMs: Long) {
        if (!active) return
        withTimeoutOrNull(maxMs) { done.first { it } }
    }

    /** Antes do primeiro movimento: cada aba montada para a tela por 40 a 80 ms, e isso aparecia como travada na abertura. */
    suspend fun settle() = await(1_500)
}
