package dev.viko.listaanimes.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset

class CsvTest {
    @Test fun plainCellsStayAsIs() {
        assertEquals("abc,12,true,", Csv.line(listOf("abc", 12, true, null)).trimEnd())
    }

    @Test fun escapesCommasQuotesAndLineBreaks() {
        assertEquals("\"a,b\"", Csv.cell("a,b"))
        assertEquals("\"diz \"\"oi\"\"\"", Csv.cell("diz \"oi\""))
        assertEquals("\"linha 1\nlinha 2\"", Csv.cell("linha 1\nlinha 2"))
        assertEquals("\"x\r\ny\"", Csv.cell("x\r\ny"))
        // Espaço nas pontas some em algumas planilhas se não tiver aspas.
        assertEquals("\" nota \"", Csv.cell(" nota "))
    }

    @Test fun tableStartsWithBomAndUsesCrlf() {
        val t = Csv.table(listOf("a", "b"), listOf(listOf("ação", "日本")))
        assertTrue(t.startsWith("\uFEFFa,b\r\n"))
        assertTrue(t.endsWith("ação,日本\r\n"))
    }

    @Test fun partialDatesAsIso() {
        assertEquals("2024-05-03", Csv.date(FuzzyDate(2024, 5, 3)))
        assertEquals("2024-05", Csv.date(FuzzyDate(2024, 5)))
        assertEquals("2024", Csv.date(FuzzyDate(2024)))
        assertEquals("", Csv.date(FuzzyDate()))
    }

    @Test fun timesInTheGivenZone() {
        assertEquals("1970-01-01 01:00", Csv.time(3600, ZoneOffset.UTC))
        assertEquals("", Csv.time(0, ZoneOffset.UTC))
    }
}
