package dev.viko.listaanimes.data.settings

import dev.viko.listaanimes.domain.Selo
import dev.viko.listaanimes.i18n.t

/**
 * Temas prontos da Aparência: cada um liga tema, cor de destaque e os extras de uma vez.
 * Depois dá para mexer em tudo em "Personalizar"; aí o tema aparece como personalizado.
 */
enum class Look(
    val label: String,
    val theme: ThemeMode,
    val accent: Accent,
    /** Selo que libera o tema (null = todos). */
    val requires: Selo? = null,
    val mimiIcon: Boolean = false,
    val mimiEggs: Boolean = true,
    val poke: Boolean = false,
) {
    PADRAO(t("Padrão"), ThemeMode.SYSTEM, Accent.TERRACOTA),
    MIMI(t("Mimi"), ThemeMode.DARK, Accent.ROSA, mimiIcon = true),
    NOITE(t("Noite"), ThemeMode.OLED, Accent.AZUL, mimiEggs = false),
    PAPEL(t("Papel"), ThemeMode.LIGHT, Accent.BRANCO, mimiEggs = false),
    PLUS(t("OLED+"), ThemeMode.OLED_PLUS, Accent.VERDE, requires = Selo.APOIADOR),
    POKE(t("Poke"), ThemeMode.OLED_PLUS, Accent.ROXO, requires = Selo.APOIADOR_1, poke = true);

    /** As configurações batem com este tema? (ícone e Mimi pela interface não contam: dá para trocar sem sair do tema). */
    fun matches(s: Settings): Boolean =
        s.theme == theme && s.accent == accent && !s.materialYou &&
            s.introPoke == poke && s.loaderPoke == poke && s.iconPoke == poke

    companion object {
        /** Temas que [perks] liberam; o da Poke só nos builds com os sprites. */
        fun available(perks: Set<Selo>, pokeAssets: Boolean): List<Look> =
            entries.filter { (it.requires == null || it.requires in perks) && (!it.poke || pokeAssets) }

        fun current(s: Settings): Look? = entries.firstOrNull { it.matches(s) }
    }
}
