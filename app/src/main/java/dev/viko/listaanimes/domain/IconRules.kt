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

    /** Mipmap do alias (o padrão .Icon_terracota_l é o contorno da Mimi; .Icon_mimi_cor a Mimi colorida; .Icon_terracota_lo o contorno terracota claro). */
    fun mipmapFor(alias: String): String = when (alias) {
        ".Icon_terracota_l" -> "ic_launcher_mimi_outline"
        ".Icon_mimi_cor" -> "ic_launcher_mimi"
        ".Icon_terracota_lo" -> "ic_launcher_terracota_l"
        else -> "ic_launcher_" + alias.removePrefix(".Icon_")
    }

    /** Alias da opção Mimi: contorno (padrão, todos) ou colorida ([colored] = apoiador com "colorida" ligada). */
    fun mimiAlias(colored: Boolean): String = if (colored) ".Icon_mimi_cor" else ".Icon_terracota_l"

    /** Alias da Orihime para a cor [accent] (nome do Accent em minúsculas) e o fundo claro/escuro. Bleach tem um só. */
    fun orihimeAlias(accent: String, dark: Boolean): String =
        if (accent == "bleach") ".Icon_orihime_bleach" else ".Icon_orihime_${accent}_${if (dark) "d" else "l"}"

    fun orihimeAliases(accents: List<String>): List<String> =
        accents.flatMap { a -> listOf(orihimeAlias(a, false), orihimeAlias(a, true)) }.distinct()

    fun isOrihime(alias: String) = alias.startsWith(".Icon_orihime_")

    /** Nome da cor mais próxima de [argb] (distância RGB com peso de luminância). */
    fun nearest(argb: Int, colors: Map<String, Int>): String? = colors.minByOrNull { (_, c) ->
        val dr = ((argb shr 16) and 0xFF) - ((c shr 16) and 0xFF)
        val dg = ((argb shr 8) and 0xFF) - ((c shr 8) and 0xFF)
        val db = (argb and 0xFF) - (c and 0xFF)
        2 * dr * dr + 4 * dg * dg + 3 * db * db
    }?.key
}
