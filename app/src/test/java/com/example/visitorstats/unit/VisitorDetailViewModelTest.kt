package com.example.visitorstats.unit

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.usecase.ObserveSavedIdsUseCase
import com.example.visitorstats.domain.usecase.SaveVisitorStatUseCase
import com.example.visitorstats.presentation.detail.VisitorDetailViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VisitorDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val observeSavedIdsUseCase: ObserveSavedIdsUseCase = mockk()
    private val saveVisitorStatUseCase: SaveVisitorStatUseCase = mockk()

    @Test
    fun `restores arguments accurately including null description and zero visits`() = runTest {
        val savedIdsFlow = MutableStateFlow<Set<Int>>(emptySet())
        every { observeSavedIdsUseCase() } returns savedIdsFlow

        val handle = SavedStateHandle(
            mapOf(
                VisitorDetailViewModel.ARG_STAT_ID to 1008,
                VisitorDetailViewModel.ARG_RAW_ID to 1008,
                VisitorDetailViewModel.ARG_DATE to "2026-12-03",
                VisitorDetailViewModel.ARG_LABEL to "Paket Data",
                VisitorDetailViewModel.ARG_NB_VISITS to 0,
                VisitorDetailViewModel.ARG_MAX_VISITS to 4210,
                VisitorDetailViewModel.ARG_INITIAL_SAVED to false
            )
        )

        val viewModel = VisitorDetailViewModel(handle, observeSavedIdsUseCase, saveVisitorStatUseCase)

        viewModel.uiState.test {
            val initial = awaitItem()
            assertEquals(1008, initial.stat.id)
            assertEquals(0, initial.stat.nbVisits)
            assertNull(initial.stat.description)
            assertFalse(initial.isSaved)

            savedIdsFlow.value = setOf(1008)
            val updated = awaitItem()
            assertTrue(updated.isSaved)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `onSaveClicked emits message on Saved and AlreadySaved`() = runTest {
        val savedIdsFlow = MutableStateFlow<Set<Int>>(emptySet())
        every { observeSavedIdsUseCase() } returns savedIdsFlow

        val handle = SavedStateHandle(
            mapOf(
                VisitorDetailViewModel.ARG_STAT_ID to 1001,
                VisitorDetailViewModel.ARG_RAW_ID to 1001,
                VisitorDetailViewModel.ARG_LABEL to "Transfer Bank"
            )
        )

        val viewModel = VisitorDetailViewModel(handle, observeSavedIdsUseCase, saveVisitorStatUseCase)
        coEvery { saveVisitorStatUseCase(any()) } returnsMany listOf(
            SaveResult.Saved,
            SaveResult.AlreadySaved
        )

        viewModel.messages.test {
            viewModel.onSaveClicked()
            assertTrue(awaitItem().contains("disimpan"))

            viewModel.onSaveClicked()
            assertTrue(awaitItem().contains("sudah tersimpan"))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
