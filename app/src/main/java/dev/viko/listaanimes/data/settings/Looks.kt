package dev.viko.listaanimes.data.settings

import dev.viko.listaanimes.domain.Selo
import dev.viko.listaanimes.i18n.t

/**
 * Temas prontos da Aparência: cada um liga tema, cor de destaque e os extras de uma vez.
 * Depois dá para mexer em tudo em "Personalizar"; aí o tema aparece como personalizado.
 */
enum class Look(
    val label: String,
    val description: String,
    val theme: ThemeMode,
    val accent: Accent,
    /** Selo que libera o tema (null = todos). */
    val requires: Selo? = null,
    val mimiIcon: Boolean = false,
    val mimiEggs: Boolean = true,
    val poke: Boolean = false,
    /** Pacote Bleach: abertura Shikai, carregamento da Pernida e ícone da Orihime. */
    val bleach: Boolean = false,
) {
    PADRAO(t("Terracota"), t("O clássico do Listonatha. Segue o claro/escuro do sistema."), ThemeMode.SYSTEM, Accent.TERRACOTA),
    MIMI(t("Mimi"), t("Escuro e rosa, com a Mimi no ícone e pelas telas."), ThemeMode.DARK, Accent.ROSA, mimiIcon = true),
    NOITE(t("Meia-noite"), t("Preto puro com azul. Economiza bateria."), ThemeMode.OLED, Accent.AZUL, mimiEggs = false),
    PAPEL(t("Papel"), t("Claro e sóbrio, em grafite. Para ler de dia."), ThemeMode.LIGHT, Accent.BRANCO, mimiEggs = false),
    PLUS(t("Aurora"), t("OLED+ verde: o destaque tinge cartões e textos."), ThemeMode.OLED_PLUS, Accent.VERDE, requires = Selo.APOIADOR),
    POKE(t("Poke"), t("Roxo, com a Poke na abertura, no ícone e no carregamento."), ThemeMode.DARK, Accent.ROXO, poke = true),
    VYTRA("Vytra UI", t("Azul-noite, cantos retos e cartões com transparência."), ThemeMode.DARK, Accent.VYTRA, mimiEggs = false),
    /** Preto puro com o cinza lavanda #DAD8E5, com a Shikai na abertura, a Pernida no carregamento e a Orihime no ícone. */
    BLEACH(t("Bleach"), t("Preto e lavanda, com a Shikai na abertura, a Pernida e a Orihime no ícone."), ThemeMode.OLED, Accent.BLEACH, mimiEggs = false, bleach = true);

    /** As configurações batem com este tema? (ícone e Mimi pela interface não contam: dá para trocar sem sair do tema). */
    fun matches(s: Settings): Boolean =
        s.theme == theme && s.accent == accent && !s.materialYou && (this != VYTRA || s.vytraStyle) &&
            s.introPoke == poke && s.loaderPoke == poke && s.iconPoke == poke &&
            s.introShikai == bleach && s.loaderPernida == bleach

    companion object {
        /** Temas que [perks] liberam; o da Poke só nos builds com os sprites. */
        fun available(perks: Set<Selo>, pokeAssets: Boolean): List<Look> =
            entries.filter { (it.requires == null || it.requires in perks) && (!it.poke || pokeAssets) }

        fun current(s: Settings): Look? = entries.firstOrNull { it.matches(s) }
    }
}
