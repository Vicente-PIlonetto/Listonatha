package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppShortcutTest {
    @Test fun search() = assertEquals(AppLink.Search, AppShortcut.fromExtra("buscar"))
    @Test fun schedule() = assertEquals(AppLink.Schedule, AppShortcut.fromExtra("agenda"))
    @Test fun myList() = assertEquals(AppLink.MyList, AppShortcut.fromExtra("lista"))
    @Test fun unknown() = assertEquals(null, AppShortcut.fromExtra("outro"))
    @Test fun roundTrip() = AppShortcut.entries.forEach { assertEquals(it.link, AppShortcut.fromExtra(it.id)) }
}
