package com.example.visitorstats.unit

import app.cash.turbine.test
import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.usecase.GetVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.ObserveSavedIdsUseCase
import com.example.visitorstats.domain.usecase.ReloadVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.SaveVisitorStatUseCase
import com.example.visitorstats.presentation.list.VisitorListEvent
import com.example.visitorstats.presentation.list.VisitorListUiState
import com.example.visitorstats.presentation.list.VisitorListViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VisitorListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val getVisitorStatsUseCase: GetVisitorStatsUseCase = mockk()
    private val observeSavedIdsUseCase: ObserveSavedIdsUseCase = mockk()
    private val saveVisitorStatUseCase: SaveVisitorStatUseCase = mockk()
    private val reloadVisitorStatsUseCase: ReloadVisitorStatsUseCase = mockk()

    private val savedIdsFlow = MutableStateFlow<Set<Int>>(emptySet())

    private val sampleList = listOf(
        VisitorStat(1001, 1001, "2026-12-01", "Transfer Bank", 1520, 1250, 1840, 120, "Desc 1"),
        VisitorStat(1008, 1008, "2026-12-03", "Paket Data", 4210, 3800, 5100, 75, null)
    )

    private fun createViewModel(): VisitorListViewModel {
        every { observeSavedIdsUseCase() } returns savedIdsFlow
        return VisitorListViewModel(
            getVisitorStatsUseCase = getVisitorStatsUseCase,
            observeSavedIdsUseCase = observeSavedIdsUseCase,
            saveVisitorStatUseCase = saveVisitorStatUseCase,
            reloadVisitorStatsUseCase = reloadVisitorStatsUseCase
        )
    }

    @Test
    fun `initial load emits Success with combined saved status`() = runTest {
        savedIdsFlow.value = setOf(1008)
        coEvery { getVisitorStatsUseCase() } returns AppResult.Success(sampleList)

        val viewModel = createViewModel()

        viewModel.uiState.test {
            val state = awaitItem() as VisitorListUiState.Success
            assertEquals(2, state.totalCount)
            assertEquals(1, state.savedCount)
            assertEquals(5730, state.totalVisits)
            assertFalse(state.items[0].isSaved)
            assertTrue(state.items[1].isSaved)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `empty list from API emits Empty state`() = runTest {
        coEvery { getVisitorStatsUseCase() } returns AppResult.Success(emptyList())

        val viewModel = createViewModel()

        viewModel.uiState.test {
            assertEquals(VisitorListUiState.Empty, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `error result from API emits Error state`() = runTest {
        coEvery { getVisitorStatsUseCase() } returns AppResult.Error("Timeout jaringan")

        val viewModel = createViewModel()

        viewModel.uiState.test {
            val state = awaitItem() as VisitorListUiState.Error
            assertEquals("Timeout jaringan", state.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `save click updates saved state and emits message on first and duplicate save`() = runTest {
        coEvery { getVisitorStatsUseCase() } returns AppResult.Success(sampleList)
        coEvery { saveVisitorStatUseCase(sampleList[0]) } coAnswers {
            savedIdsFlow.value = savedIdsFlow.value + sampleList[0].id
            SaveResult.Saved
        }

        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onSaveClicked(sampleList[0])
            val savedEvent = awaitItem() as VisitorListEvent.ShowMessage
            assertTrue(savedEvent.message.contains("disimpan"))

            coEvery { saveVisitorStatUseCase(sampleList[0]) } returns SaveResult.AlreadySaved
            viewModel.onSaveClicked(sampleList[0])
            val duplicateEvent = awaitItem() as VisitorListEvent.ShowMessage
            assertTrue(duplicateEvent.message.contains("sudah tersimpan"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `reload click resets saved ids and emits entrance animation plus confirmation`() = runTest {
        savedIdsFlow.value = setOf(1001, 1008)
        coEvery { getVisitorStatsUseCase() } returns AppResult.Success(sampleList)
        coEvery { reloadVisitorStatsUseCase() } coAnswers {
            savedIdsFlow.value = emptySet()
            AppResult.Success(sampleList)
        }

        val viewModel = createViewModel()

        viewModel.events.test {
            viewModel.onReloadClicked()
            assertEquals(VisitorListEvent.TriggerListEntranceAnimation, awaitItem())
            val msg = awaitItem() as VisitorListEvent.ShowMessage
            assertTrue(msg.message.contains("dibersihkan"))
            cancelAndIgnoreRemainingEvents()
        }

        viewModel.uiState.test {
            val state = awaitItem() as VisitorListUiState.Success
            assertEquals(0, state.savedCount)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
