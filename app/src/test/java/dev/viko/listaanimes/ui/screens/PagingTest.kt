package dev.viko.listaanimes.ui.screens

import dev.viko.listaanimes.data.repo.Paged
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PagingTest {
    @Before fun main() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun reset() = Dispatchers.resetMain()

    /** O esqueleto só aparece com loading e sem refreshing: a primeira carga ficava com a tela vazia. */
    @Test fun firstLoadIsNotARefresh() {
        val answer = CompletableDeferred<Paged<Int>>()
        val vm = PagedViewModel { answer.await() }
        vm.start()
        assertTrue(vm.loading.value)
        assertFalse(vm.refreshing.value)
        answer.complete(Paged(listOf(1), false))
        assertFalse(vm.loading.value)
        assertEquals(listOf(1), vm.items.value)
    }

    @Test fun pullingIsARefresh() {
        var answer = CompletableDeferred(Paged(listOf(1), false))
        val vm = PagedViewModel { answer.await() }
        vm.start()
        answer = CompletableDeferred()
        vm.refresh()
        assertTrue(vm.refreshing.value)
    }

    /** O AniList às vezes manda uma página sem nada que o app mostre, mas diz que há mais. */
    @Test fun anEmptyPageKeepsLooking() {
        val asked = mutableListOf<Int>()
        val vm = PagedViewModel { p -> asked += p; if (p < 3) Paged(emptyList(), true) else Paged(listOf(7), true) }
        vm.start()
        assertEquals(listOf(1, 2, 3), asked)
        assertEquals(listOf(7), vm.items.value)
        vm.nextPage()
        assertEquals(4, asked.last())
    }

    @Test fun stopsLookingAfterAFewEmptyPages() {
        val asked = mutableListOf<Int>()
        val vm = PagedViewModel<Int> { p -> asked += p; Paged(emptyList(), true) }
        vm.start()
        assertEquals(listOf(1, 2, 3), asked)
        assertFalse(vm.loading.value)
    }
}
