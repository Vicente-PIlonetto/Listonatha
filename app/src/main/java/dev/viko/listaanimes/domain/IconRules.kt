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

    /** Mimi colorida nos ícones de cor? Só apoiadores; null = selos ainda não carregaram (não mexe no ícone). */
    fun useColored(wants: Boolean, supporter: Boolean?): Boolean? = when {
        !wants -> false
        supporter == null -> null
        else -> supporter
    }

    /**
     * Ícone da Mimi? É o padrão desde a v1.5.0. [choice] é o que a pessoa escolheu (null = nunca escolheu);
     * quem já tinha fixado um ícone de cor ([pickedColor]) ou está com um de cor ativo ([activeIsColor], vindo da 1.4.4)
     * continua com ele: trocar o componente faz o atalho sumir da tela inicial.
     */
    fun useMimi(choice: Boolean?, pickedColor: Boolean, activeIsColor: Boolean = false): Boolean =
        choice ?: !(pickedColor || activeIsColor)

    /**
     * Aliases ativos a partir do estado de cada um no PackageManager (0 = padrão do manifesto, 1 = ligado, 2 = desligado).
     * Só [manifestDefault] vem ligado pelo manifesto.
     */
    fun activeAliases(states: Map<String, Int>, manifestDefault: String): Set<String> =
        states.filter { (alias, state) -> state == 1 || (state == 0 && alias == manifestDefault) }.keys

    /** Precisa mexer se o ativo não for exatamente o alvo (nenhum, outro, ou mais de um). */
    fun needsChange(active: Set<String>, target: String): Boolean = active != setOf(target)

    /** Mipmap do alias (o padrão .Icon_terracota_l é a Mimi; .Icon_terracota_lo é o contorno terracota claro). */
    fun mipmapFor(alias: String): String = when (alias) {
        ".Icon_terracota_l" -> "ic_launcher_mimi"
        ".Icon_terracota_lo" -> "ic_launcher_terracota_l"
        else -> "ic_launcher_" + alias.removePrefix(".Icon_")
    }
}
