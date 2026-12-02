package dev.viko.listaanimes.domain

object IconRules {
    /**
     * Usar o ícone CCL? null = ainda não se sabe se a conta é early adopter (selos não carregaram);
     * nesse caso o ícone atual fica como está, para não trocar à toa.
     */
    fun useCcl(wantsCcl: Boolean, earlyAdopter: Boolean?): Boolean? = when {
        !wantsCcl -> false
        earlyAdopter == null -> null
        else -> earlyAdopter
    }
}
