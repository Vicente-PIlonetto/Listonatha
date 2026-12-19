package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IconRulesTest {
    @Test fun cclWhenWantedAndEarlyAdopter() = assertEquals(true, IconRules.useCcl(wantsCcl = true, earlyAdopter = true))
    @Test fun colorWhenNotEarlyAdopter() = assertEquals(false, IconRules.useCcl(wantsCcl = true, earlyAdopter = false))
    @Test fun colorWhenNotWanted() = assertEquals(false, IconRules.useCcl(wantsCcl = false, earlyAdopter = null))
    @Test fun undecidedWhileSelosUnknown() = assertEquals(null, IconRules.useCcl(wantsCcl = true, earlyAdopter = null))

    @Test fun mimiIsDefaultForNewInstalls() = assertEquals(true, IconRules.useMimi(choice = null, pickedColor = false))
    @Test fun pickedColorKeepsColorIcon() = assertEquals(false, IconRules.useMimi(choice = null, pickedColor = true))
    @Test fun explicitChoiceWins() {
        assertEquals(false, IconRules.useMimi(choice = false, pickedColor = false))
        assertEquals(true, IconRules.useMimi(choice = true, pickedColor = true))
    }

    /** Atualizando com um ícone de cor fixado, a Mimi (ligada pelo manifesto) também está ativa: precisa desligar. */
    @Test fun twoActiveIconsNeedFixing() {
        val active = IconRules.activeAliases(mapOf(".Icon_vermelho_d" to ENABLED, ".Icon_mimi" to DEFAULT), manifestDefault = ".Icon_mimi")
        assertEquals(setOf(".Icon_vermelho_d", ".Icon_mimi"), active)
        assertEquals(true, IconRules.needsChange(active, target = ".Icon_vermelho_d"))
    }

    @Test fun onlyTargetActiveIsFine() {
        val active = IconRules.activeAliases(mapOf(".Icon_vermelho_d" to ENABLED, ".Icon_mimi" to DISABLED), manifestDefault = ".Icon_mimi")
        assertEquals(false, IconRules.needsChange(active, target = ".Icon_vermelho_d"))
    }

    @Test fun defaultStateFollowsManifest() {
        val active = IconRules.activeAliases(mapOf(".Icon_terracota_l" to DEFAULT, ".Icon_mimi" to DEFAULT), manifestDefault = ".Icon_mimi")
        assertEquals(setOf(".Icon_mimi"), active)
    }

    /** Mimi colorida nos ícones de cor: só apoiadores; sem saber ainda (selos não carregaram), não mexe. */
    @Test fun coloredOnlyForSupporters() {
        assertEquals(false, IconRules.useColored(wants = false, supporter = true))
        assertEquals(true, IconRules.useColored(wants = true, supporter = true))
        assertEquals(false, IconRules.useColored(wants = true, supporter = false))
        assertEquals(null, IconRules.useColored(wants = true, supporter = null))
    }

    /** Desenho do atalho fixado na tela inicial: o mesmo mipmap do ícone ativo. */
    @Test fun mipmapForEachAlias() {
        assertEquals("ic_launcher_mimi_outline", IconRules.mipmapFor(".Icon_terracota_l"))
        assertEquals("ic_launcher_mimi", IconRules.mipmapFor(".Icon_mimi_cor"))
        assertEquals("ic_launcher_terracota_l", IconRules.mipmapFor(".Icon_terracota_lo"))
        assertEquals("ic_launcher_roxo_d", IconRules.mipmapFor(".Icon_roxo_d"))
        assertEquals("ic_launcher_azul_l_cor", IconRules.mipmapFor(".Icon_azul_l_cor"))
        assertEquals("ic_launcher_ccl", IconRules.mipmapFor(".Icon_ccl"))
    }

    private companion object { const val DEFAULT = 0; const val ENABLED = 1; const val DISABLED = 2 }

    /** Vinda da 1.4.4 com o ícone de uma cor ativo: continua nele (trocar some com o atalho da tela inicial). */
    @Test fun upgraderKeepsActiveColorIcon() {
        assertEquals(false, IconRules.useMimi(choice = null, pickedColor = false, activeIsColor = true))
        assertEquals(true, IconRules.useMimi(choice = null, pickedColor = false, activeIsColor = false))
        assertEquals(true, IconRules.useMimi(choice = true, pickedColor = false, activeIsColor = true))
    }

    /** Ícone padrão: a Mimi só no contorno. A Mimi colorida é dos apoiadores (com "colorida" ligada). */
    @Test fun coloredMimiIconOnlyForSupporters() {
        assertEquals(".Icon_terracota_l", IconRules.mimiAlias(colored = false))
        assertEquals(".Icon_mimi_cor", IconRules.mimiAlias(colored = true))
    }
}

class OrihimeIconRulesTest {
    @Test fun aliasFollowsAccentAndDarkness() {
        assertEquals(".Icon_orihime_azul_l", IconRules.orihimeAlias("azul", dark = false))
        assertEquals(".Icon_orihime_azul_d", IconRules.orihimeAlias("azul", dark = true))
        assertEquals(".Icon_orihime_bleach", IconRules.orihimeAlias("bleach", dark = false))
        assertEquals(".Icon_orihime_bleach", IconRules.orihimeAlias("bleach", dark = true))
    }

    @Test fun seventeenAliasesForEightColorsPlusBleach() {
        val all = IconRules.orihimeAliases(listOf("terracota", "azul", "verde", "rosa", "roxo", "ambar", "vermelho", "branco", "bleach"))
        assertEquals(17, all.size)
        assertEquals(true, all.all { IconRules.isOrihime(it) })
    }

    @Test fun mipmapMatchesResourceName() =
        assertEquals("ic_launcher_orihime_rosa_d", IconRules.mipmapFor(".Icon_orihime_rosa_d"))

    @Test fun onlyOneActiveAfterSwitch() {
        // O padrão (Mimi) continua ativo pelo manifesto até alguém escolher outro.
        val states = mapOf(".Icon_terracota_l" to 0, ".Icon_orihime_azul_l" to 0)
        assertEquals(setOf(".Icon_terracota_l"), IconRules.activeAliases(states, ".Icon_terracota_l"))
        assertEquals(true, IconRules.needsChange(setOf(".Icon_terracota_l"), ".Icon_orihime_azul_l"))
    }

    @Test fun nearestColorPicksClosest() {
        val colors = mapOf("AZUL" to 0xFF1E6FCF.toInt(), "VERDE" to 0xFF23893F.toInt(), "ROSA" to 0xFFCC3A78.toInt())
        assertEquals("AZUL", IconRules.nearest(0xFF2A78D8.toInt(), colors))
        assertEquals("ROSA", IconRules.nearest(0xFFE0407F.toInt(), colors))
    }
}
