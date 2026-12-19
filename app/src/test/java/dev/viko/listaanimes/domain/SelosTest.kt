package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SelosTest {
    private val json = """{"early_adopter": ["clips1806", "Ana"], "apoiador": ["ana"]}"""

    @Test fun readsEarlyAdopter() = assertEquals(setOf(Selo.EARLY_ADOPTER), Selos.parse(json).of("clips1806"))
    @Test fun namesIgnoreCase() = assertEquals(setOf(Selo.EARLY_ADOPTER), Selos.parse(json).of("Clips1806"))
    @Test fun nameInBothListsGetsBoth() = assertEquals(setOf(Selo.EARLY_ADOPTER, Selo.APOIADOR), Selos.parse(json).of("ANA"))
    @Test fun unknownNameHasNone() = assertEquals(emptySet<Selo>(), Selos.parse(json).of("outro"))
    @Test fun unknownKeyIgnored() = assertEquals(emptySet<Selo>(), Selos.parse("""{"xyz": ["a"]}""").of("a"))
    @Test fun garbageIsEmpty() = assertEquals(emptySet<Selo>(), Selos.parse("lixo").of("clips1806"))
    @Test fun parseOrNullRejectsGarbage() = assertEquals(null, Selos.parseOrNull("<html>portal</html>"))
    @Test fun parseOrNullRejectsNonObject() = assertEquals(null, Selos.parseOrNull("[1,2]"))
    @Test fun readsSpecialSelos() = assertEquals(
        setOf(Selo.APOIADOR_1, Selo.EARLY_SUPPORTER, Selo.APOIADOR, Selo.EARLY_ADOPTER),
        Selos.parse("""{"early_adopter": ["Thigasbm"], "apoiador": ["Thigasbm"], "early_supporter": ["thigasbm"], "apoiador_1": ["Thigasbm"]}""").of("Thigasbm"),
    )
    @Test fun onlyNewSelosAreSpecial() = assertEquals(setOf(Selo.DEV, Selo.APOIADOR_1, Selo.APOIADOR_2, Selo.EARLY_SUPPORTER), Selo.entries.filter { it.special }.toSet())
    @Test fun parseOrNullAcceptsValid() = assertEquals(setOf(Selo.EARLY_ADOPTER), Selos.parseOrNull(json)?.of("clips1806"))
}
