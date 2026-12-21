package dev.viko.listaanimes.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBlockerTest {
    @Test fun samsungComOneUi6() { assertTrue(AutoBlocker.mayBlock("samsung", 34)); assertTrue(AutoBlocker.mayBlock("Samsung", 36)) }
    @Test fun samsungAntigoNaoTem() = assertFalse(AutoBlocker.mayBlock("samsung", 33))
    @Test fun outrasMarcasNao() { assertFalse(AutoBlocker.mayBlock("Xiaomi", 35)); assertFalse(AutoBlocker.mayBlock(null, 35)) }
}
