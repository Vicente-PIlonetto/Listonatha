package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionTest {
    @Test fun addsWhenMissing() = assertEquals(setOf(1, 2), Selection.toggle(setOf(1), 2))
    @Test fun removesWhenPresent() = assertEquals(setOf(1), Selection.toggle(setOf(1, 2), 2))
    @Test fun allOfGroupWhenSomeMissing() = assertEquals(setOf(1, 2, 3, 9), Selection.toggleAll(setOf(1, 9), listOf(1, 2, 3)))
    @Test fun clearsGroupWhenAllSelected() = assertEquals(setOf(9), Selection.toggleAll(setOf(1, 2, 3, 9), listOf(1, 2, 3)))
}
