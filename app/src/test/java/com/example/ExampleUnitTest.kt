package com.example

import com.example.domain.PakCarrier
import com.example.domain.PakOperatorDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun detectsPakistaniCarriersAndPtcl() {
        assertEquals(PakCarrier.JAZZ, PakOperatorDetector.detect("03001234567")?.carrier)
        assertEquals(PakCarrier.TELENOR, PakOperatorDetector.detect("+923401234567")?.carrier)
        assertEquals(PakCarrier.ZONG, PakOperatorDetector.detect("03121234567")?.carrier)
        assertEquals(PakCarrier.UFONE, PakOperatorDetector.detect("03331234567")?.carrier)

        val ptclLahore = PakOperatorDetector.detect("04235761234")
        assertNotNull(ptclLahore)
        assertEquals(PakCarrier.PTCL, ptclLahore?.carrier)
        assertTrue(ptclLahore?.title?.contains("Lahore") == true)
    }

    @Test
    fun convertsPlus92FormatProperly() {
        assertEquals("+923001234567", PakOperatorDetector.convertPlus92Preference("03001234567", true))
        assertEquals("03001234567", PakOperatorDetector.convertPlus92Preference("+923001234567", false))
    }

    @Test
    fun t9MatchesContactNamesAndNumbers() {
        assertTrue(PakOperatorDetector.matchesT9("254", "Ali Khan", "03001234567"))
        assertTrue(PakOperatorDetector.matchesT9("0300", "Ali Khan", "+923001234567"))
    }
}
