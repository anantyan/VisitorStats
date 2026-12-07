package com.example.visitorstats.unit

import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.repository.VisitorStatRepository
import com.example.visitorstats.domain.usecase.GetVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.ObserveSavedIdsUseCase
import com.example.visitorstats.domain.usecase.ReloadVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.SaveVisitorStatUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class VisitorStatUseCasesTest {

    private val repository: VisitorStatRepository = mockk()

    private val sampleStat = VisitorStat(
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

    @Test
    fun `getVisitorStatsUseCase delegates to repository`() = runTest {
        val expected = AppResult.Success(listOf(sampleStat))
        coEvery { repository.fetchVisitorStats() } returns expected

        val result = GetVisitorStatsUseCase(repository).invoke()

        assertEquals(expected, result)
        coVerify(exactly = 1) { repository.fetchVisitorStats() }
    }

    @Test
    fun `observeSavedIdsUseCase exposes repository flow`() {
        val expectedFlow = flowOf(setOf(1001, 1002))
        every { repository.observeSavedIds() } returns expectedFlow

        val flow = ObserveSavedIdsUseCase(repository).invoke()

        assertEquals(expectedFlow, flow)
    }

    @Test
    fun `saveVisitorStatUseCase returns Saved and AlreadySaved results`() = runTest {
        val useCase = SaveVisitorStatUseCase(repository)
        coEvery { repository.saveVisitorStat(sampleStat) } returnsMany listOf(
            SaveResult.Saved,
            SaveResult.AlreadySaved
        )

        assertEquals(SaveResult.Saved, useCase(sampleStat))
        assertEquals(SaveResult.AlreadySaved, useCase(sampleStat))
    }

    @Test
    fun `reloadVisitorStatsUseCase clears local database before fetching fresh stats`() = runTest {
        val expected = AppResult.Success(listOf(sampleStat))
        coEvery { repository.clearAllSavedStats() } returns Unit
        coEvery { repository.fetchVisitorStats() } returns expected

        val result = ReloadVisitorStatsUseCase(repository).invoke()

        assertEquals(expected, result)
        coVerifyOrder {
            repository.clearAllSavedStats()
            repository.fetchVisitorStats()
        }
    }
}
