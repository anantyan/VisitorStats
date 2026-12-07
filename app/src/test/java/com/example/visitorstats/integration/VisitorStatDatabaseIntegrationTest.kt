package com.example.visitorstats.integration

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.example.visitorstats.data.local.VisitorStatsDatabase
import com.example.visitorstats.data.local.dao.VisitorStatDao
import com.example.visitorstats.data.local.entity.SavedVisitorStatEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class VisitorStatDatabaseIntegrationTest {

    private lateinit var database: VisitorStatsDatabase
    private lateinit var dao: VisitorStatDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, VisitorStatsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.visitorStatDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndRetrievePreservesZeroAndNullFields() = runTest {
        val zeroEntity = SavedVisitorStatEntity(
            id = 1006,
            rawId = 1006,
            date = "2026-12-02",
            label = "Pembayaran BPJS",
            nbVisits = 0,
            nbUniqVisitors = 0,
            nbActions = 0,
            avgTimeOnPage = 0,
            description = "Halaman pembayaran BPJS"
        )
        val nullDescEntity = SavedVisitorStatEntity(
            id = 1008,
            rawId = 1008,
            date = "2026-12-03",
            label = "Paket Data",
            nbVisits = 4210,
            nbUniqVisitors = 3800,
            nbActions = 5100,
            avgTimeOnPage = 75,
            description = null
        )

        assertNotEquals(-1L, dao.insertIgnore(zeroEntity))
        assertNotEquals(-1L, dao.insertIgnore(nullDescEntity))

        val saved = dao.getAllSaved()
        assertEquals(2, saved.size)

        val restoredNull = saved.first { it.id == 1008 }
        assertNull(restoredNull.description)
        assertEquals(4210, restoredNull.nbVisits)

        val restoredZero = saved.first { it.id == 1006 }
        assertEquals(0, restoredZero.nbVisits)
    }

    @Test
    fun duplicateInsertIsIgnoredAndDoesNotCreateDuplicateRows() = runTest {
        val entity = SavedVisitorStatEntity(
            id = 1001,
            rawId = 1001,
            date = "2026-12-01",
            label = "Transfer Bank",
            nbVisits = 1520,
            nbUniqVisitors = 1250,
            nbActions = 1840,
            avgTimeOnPage = 120,
            description = "Halaman transfer antar bank"
        )

        val firstRowId = dao.insertIgnore(entity)
        val secondRowId = dao.insertIgnore(entity.copy(label = "Modified Duplicate"))

        assertNotEquals(-1L, firstRowId)
        assertEquals(-1L, secondRowId)
        assertEquals(1, dao.countSaved())
        assertEquals("Transfer Bank", dao.getAllSaved().single().label)
    }

    @Test
    fun observeSavedIdsEmitsOnInsertAndDeleteAll() = runTest {
        val entity = SavedVisitorStatEntity(
            id = 1010,
            rawId = 1010,
            date = "2026-12-04",
            label = "Riwayat Transaksi",
            nbVisits = 12580,
            nbUniqVisitors = 9850,
            nbActions = 15400,
            avgTimeOnPage = 180,
            description = "Halaman riwayat transaksi pengguna"
        )

        dao.observeSavedIds().test {
            assertEquals(emptyList<Int>(), awaitItem())

            dao.insertIgnore(entity)
            assertEquals(listOf(1010), awaitItem())

            dao.deleteAll()
            assertEquals(emptyList<Int>(), awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }
}
