package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class DevTapsTest {
    private fun taps(n: Int, every: Long = 300, on: Boolean = false): List<DevTaps.Result> {
        var s = DevTaps.State()
        return (1..n).map { i -> DevTaps.tap(s, i * every, on).also { s = it.first }.second }
    }

    @Test fun sevenTapsEnable() {
        val r = taps(7)
        assertEquals(DevTaps.Result.Nothing, r[0])
        assertEquals(DevTaps.Result.Nothing, r[1])
        assertEquals(DevTaps.Result.Remaining(4), r[2])
        assertEquals(DevTaps.Result.Remaining(1), r[5])
        assertEquals(DevTaps.Result.Enabled, r[6])
    }

    @Test fun slowTapsStartOver() {
        val r = taps(7, every = 2_500)
        assertEquals(List(7) { DevTaps.Result.Nothing }, r)
    }

    @Test fun alreadyOnSaysSo() = assertEquals(DevTaps.Result.AlreadyOn, taps(1, on = true).single())

    @Test fun countResetsAfterEnabling() {
        val r = taps(14)
        assertEquals(DevTaps.Result.Enabled, r[13])
    }
}
