package com.example.visitorstats.integration

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.example.visitorstats.data.local.VisitorStatsDatabase
import com.example.visitorstats.data.remote.api.VisitorStatApiService
import com.example.visitorstats.data.repository.VisitorStatRepositoryImpl
import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class VisitorStatRepositoryIntegrationTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var database: VisitorStatsDatabase
    private lateinit var repository: VisitorStatRepositoryImpl

    @OptIn(ExperimentalCoroutinesApi::class)
    @Before
    fun setup() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val apiService = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(VisitorStatApiService::class.java)

        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, VisitorStatsDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        repository = VisitorStatRepositoryImpl(
            apiService = apiService,
            dao = database.visitorStatDao(),
            ioDispatcher = UnconfinedTestDispatcher()
        )
    }

    @After
    fun tearDown() {
        database.close()
        mockWebServer.shutdown()
    }

    @Test
    fun fetchSavePreventDuplicateAndReloadWorkflow() = runTest {
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(SAMPLE_TEN_ITEMS_JSON))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody(SAMPLE_TEN_ITEMS_JSON))

        // 1. Fetch from MockWebServer via real Retrofit
        val fetchResult = repository.fetchVisitorStats() as AppResult.Success
        assertEquals(10, fetchResult.data.size)

        val bpjsItem = fetchResult.data.first { it.id == 1006 }
        assertEquals(0, bpjsItem.nbVisits)

        val paketDataItem = fetchResult.data.first { it.id == 1008 }
        assertNull(paketDataItem.description)

        // 2. Save item into real Room DB & verify duplicate prevention
        assertEquals(SaveResult.Saved, repository.saveVisitorStat(paketDataItem))
        assertEquals(SaveResult.AlreadySaved, repository.saveVisitorStat(paketDataItem))
        assertEquals(1, database.visitorStatDao().countSaved())

        // 3. Reload flow: clear Room DB and re-fetch from API
        repository.observeSavedIds().test {
            assertEquals(setOf(1008), awaitItem())

            repository.clearAllSavedStats()
            assertEquals(emptySet<Int>(), awaitItem())

            val reloadedResult = repository.fetchVisitorStats() as AppResult.Success
            assertEquals(10, reloadedResult.data.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun serverHttpErrorAndFailureStatusReturnAppResultErrorSafely() = runTest {
        mockWebServer.enqueue(MockResponse().setResponseCode(500))
        val httpError = repository.fetchVisitorStats()
        assertTrue(httpError is AppResult.Error)

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status": false, "message": "Maintenance", "data": []}""")
        )
        val statusError = repository.fetchVisitorStats() as AppResult.Error
        assertEquals("Maintenance", statusError.message)
    }

    @Test
    fun emptyDataArrayAndMalformedJsonHandledWithoutCrash() = runTest {
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"status": true, "message": "Success", "data": []}""")
        )
        val emptySuccess = repository.fetchVisitorStats() as AppResult.Success
        assertTrue(emptySuccess.data.isEmpty())

        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("{invalid_json")
        )
        val malformedError = repository.fetchVisitorStats()
        assertTrue(malformedError is AppResult.Error)
    }

    companion object {
        private val SAMPLE_TEN_ITEMS_JSON = """
            {
              "status": true,
              "message": "Success",
              "data": [
                {"id": 1001, "date": "2026-12-01", "label": "Transfer Bank", "nb_visits": 1520, "nb_uniq_visitors": 1250, "nb_actions": 1840, "avg_time_on_page": 120, "description": "Halaman transfer antar bank"},
                {"id": 1002, "date": "2026-12-01", "label": "Pembelian Pulsa", "nb_visits": 2340, "nb_uniq_visitors": 2100, "nb_actions": 2850, "avg_time_on_page": 85, "description": "Halaman pembelian pulsa semua operator"},
                {"id": 1003, "date": "2026-12-01", "label": "Pembayaran PLN", "nb_visits": 1850, "nb_uniq_visitors": 1620, "nb_actions": 2130, "avg_time_on_page": 95, "description": "Halaman pembayaran tagihan listrik"},
                {"id": 1004, "date": "2026-12-02", "label": "Top Up E-Wallet", "nb_visits": 3250, "nb_uniq_visitors": 2890, "nb_actions": 4100, "avg_time_on_page": 65, "description": "Halaman pengisian saldo dompet digital"},
                {"id": 1005, "date": "2026-12-02", "label": "Pembayaran PDAM", "nb_visits": 780, "nb_uniq_visitors": 650, "nb_actions": 920, "avg_time_on_page": 110, "description": "Halaman pembayaran tagihan air"},
                {"id": 1006, "date": "2026-12-02", "label": "Pembayaran BPJS", "nb_visits": 0, "nb_uniq_visitors": 0, "nb_actions": 0, "avg_time_on_page": 0, "description": "Halaman pembayaran BPJS"},
                {"id": 1007, "date": "2026-12-03", "label": "Transfer Bank", "nb_visits": 1890, "nb_uniq_visitors": 1450, "nb_actions": 2200, "avg_time_on_page": 135, "description": "Halaman transfer antar bank"},
                {"id": 1008, "date": "2026-12-03", "label": "Paket Data", "nb_visits": 4210, "nb_uniq_visitors": 3800, "nb_actions": 5100, "avg_time_on_page": 75, "description": null},
                {"id": 1009, "date": "2026-12-03", "label": "Pembayaran Internet dan TV Kabel", "nb_visits": 920, "nb_uniq_visitors": 810, "nb_actions": 1150, "avg_time_on_page": 105, "description": "Halaman pembayaran internet dan TV kabel"},
                {"id": 1010, "date": "2026-12-04", "label": "Riwayat Transaksi", "nb_visits": 12580, "nb_uniq_visitors": 9850, "nb_actions": 15400, "avg_time_on_page": 180, "description": "Halaman riwayat transaksi pengguna"}
              ]
            }
        """.trimIndent()
    }
}
