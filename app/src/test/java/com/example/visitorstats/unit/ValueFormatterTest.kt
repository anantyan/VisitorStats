package com.example.visitorstats.unit

import com.example.visitorstats.domain.util.ValueFormatter
import org.junit.Assert.assertEquals
import org.junit.Test

class ValueFormatterTest {

    @Test
    fun `formatText returns dash for null or blank and trims valid text`() {
        assertEquals("-", ValueFormatter.formatText(null))
        assertEquals("-", ValueFormatter.formatText(""))
        assertEquals("-", ValueFormatter.formatText("   "))
        assertEquals("Transfer Bank", ValueFormatter.formatText("  Transfer Bank  "))
    }

    @Test
    fun `formatNumber returns dash for null and grouped integer for numbers including zero`() {
        assertEquals("-", ValueFormatter.formatNumber(null))
        assertEquals("0", ValueFormatter.formatNumber(0))
        assertEquals("780", ValueFormatter.formatNumber(780))
        assertEquals("1.520", ValueFormatter.formatNumber(1520))
        assertEquals("12.580", ValueFormatter.formatNumber(12580))
    }

    @Test
    fun `formatDuration returns dash for null and formatted detik for integers`() {
        assertEquals("-", ValueFormatter.formatDuration(null))
        assertEquals("0 detik", ValueFormatter.formatDuration(0))
        assertEquals("120 detik", ValueFormatter.formatDuration(120))
        assertEquals("1.200 detik", ValueFormatter.formatDuration(1200))
    }

    @Test
    fun `formatId returns dash for null and hash-prefixed id otherwise`() {
        assertEquals("-", ValueFormatter.formatId(null))
        assertEquals("#1008", ValueFormatter.formatId(1008))
    }

    @Test
    fun `calculateTrafficProgress handles null zero and positive shares`() {
        assertEquals(0, ValueFormatter.calculateTrafficProgress(null, 1000))
        assertEquals(0, ValueFormatter.calculateTrafficProgress(0, 1000))
        assertEquals(0, ValueFormatter.calculateTrafficProgress(500, 0))
        assertEquals(4, ValueFormatter.calculateTrafficProgress(1, 10000))
        assertEquals(50, ValueFormatter.calculateTrafficProgress(500, 1000))
        assertEquals(100, ValueFormatter.calculateTrafficProgress(1500, 1000))
    }
}
