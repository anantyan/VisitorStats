package com.example.visitorstats.unit

import com.example.visitorstats.data.mapper.toDomain
import com.example.visitorstats.data.mapper.toEntity
import com.example.visitorstats.data.remote.dto.VisitorStatDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VisitorStatMapperTest {

    @Test
    fun `dto toDomain maps all fields and preserves null description`() {
        val dto = VisitorStatDto(
            id = 1008,
            date = "2026-12-03",
            label = "Paket Data",
            nbVisits = 4210,
            nbUniqVisitors = 3800,
            nbActions = 5100,
            avgTimeOnPage = 75,
            description = null
        )

        val domain = dto.toDomain(fallbackIndex = 7)

        assertEquals(1008, domain.id)
        assertEquals(1008, domain.rawId)
        assertEquals("2026-12-03", domain.date)
        assertEquals("Paket Data", domain.label)
        assertEquals(4210, domain.nbVisits)
        assertEquals(3800, domain.nbUniqVisitors)
        assertEquals(5100, domain.nbActions)
        assertEquals(75, domain.avgTimeOnPage)
        assertNull(domain.description)
    }

    @Test
    fun `dto toDomain assigns negative fallback id when raw id is null`() {
        val dto = VisitorStatDto(
            id = null,
            date = null,
            label = null,
            nbVisits = null,
            nbUniqVisitors = null,
            nbActions = null,
            avgTimeOnPage = null,
            description = null
        )

        val domain = dto.toDomain(fallbackIndex = 2)

        assertEquals(-3, domain.id)
        assertNull(domain.rawId)
        assertNull(domain.label)
        assertNull(domain.nbVisits)
    }

    @Test
    fun `domain toEntity and entity toDomain round-trips accurately`() {
        val dto = VisitorStatDto(
            id = 1006,
            date = "2026-12-02",
            label = "Pembayaran BPJS",
            nbVisits = 0,
            nbUniqVisitors = 0,
            nbActions = 0,
            avgTimeOnPage = 0,
            description = "Halaman pembayaran BPJS"
        )
        val domain = dto.toDomain(0)

        val restored = domain.toEntity().toDomain()

        assertEquals(domain, restored)
    }
}
