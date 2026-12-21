package dev.viko.listaanimes.domain

/**
 * Bloqueador automático (Auto Blocker) do One UI 6 em diante: quando ligado, o Samsung recusa instalar
 * APKs vindos de fora das lojas, inclusive a atualização baixada pelo app. O app não consegue saber se está
 * ligado, então o aviso aparece em todo Samsung com Android 14 ou mais novo.
 */
object AutoBlocker {
    fun mayBlock(manufacturer: String?, sdk: Int): Boolean =
        manufacturer?.trim()?.equals("samsung", ignoreCase = true) == true && sdk >= 34
}
