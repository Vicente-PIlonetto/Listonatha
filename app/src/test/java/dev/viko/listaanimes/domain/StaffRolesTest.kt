package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class StaffRolesTest {
    private data class W(val id: Int)
    private data class C(val id: Int)

    @Test fun baseRoleDropsDetails() {
        assertEquals("Key Animation", StaffRoles.baseRole("Key Animation (ep 3)"))
        assertEquals("Director", StaffRoles.baseRole("Director"))
        assertEquals("?", StaffRoles.baseRole(null))
    }

    @Test fun groupsByRoleBiggestFirstWithoutRepeats() {
        val g = StaffRoles.byRole(
            listOf(W(1) to "Director", W(2) to "Key Animation (ep 1)", W(2) to "Key Animation (ep 5)", W(3) to "Key Animation (OP)", W(4) to "Storyboard"),
            id = { it.id },
        )
        assertEquals(listOf("Key Animation", "Director", "Storyboard"), g.map { it.first })
        assertEquals(listOf(W(2), W(3)), g[0].second)
    }

    @Test fun sameWorkInTwoRolesAppearsInBoth() {
        val g = StaffRoles.byRole(listOf(W(1) to "Director", W(1) to "Storyboard (eps 1-2)"), id = { it.id })
        assertEquals(2, g.size)
        g.forEach { assertEquals(listOf(W(1)), it.second) }
    }

    @Test fun voicesGroupedByCharacterKeepingOrder() {
        val v = StaffRoles.byCharacter(
            listOf(W(10) to listOf(C(1)), W(11) to listOf(C(2), C(1)), W(10) to listOf(C(1))),
            characterId = { it.id }, mediaId = { it.id },
        )
        assertEquals(listOf(C(1), C(2)), v.map { it.character })
        assertEquals(listOf(W(10), W(11)), v[0].media)
        assertEquals(listOf(W(11)), v[1].media)
    }
}
