package com.example.visitorstats.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.usecase.ObserveSavedIdsUseCase
import com.example.visitorstats.domain.usecase.SaveVisitorStatUseCase
import com.example.visitorstats.domain.util.ValueFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VisitorDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeSavedIdsUseCase: ObserveSavedIdsUseCase,
    private val saveVisitorStatUseCase: SaveVisitorStatUseCase
) : ViewModel() {

    private val stat = VisitorStat(
        id = savedStateHandle.get<Int>(ARG_STAT_ID) ?: -1,
        rawId = savedStateHandle.get<Int>(ARG_RAW_ID),
        date = savedStateHandle.get<String>(ARG_DATE),
        label = savedStateHandle.get<String>(ARG_LABEL),
        nbVisits = savedStateHandle.get<Int>(ARG_NB_VISITS),
        nbUniqVisitors = savedStateHandle.get<Int>(ARG_NB_UNIQ_VISITORS),
        nbActions = savedStateHandle.get<Int>(ARG_NB_ACTIONS),
        avgTimeOnPage = savedStateHandle.get<Int>(ARG_AVG_TIME_ON_PAGE),
        description = savedStateHandle.get<String>(ARG_DESCRIPTION)
    )

    private val maxVisits: Int = (savedStateHandle.get<Int>(ARG_MAX_VISITS) ?: 1).coerceAtLeast(1)

    val uiState: StateFlow<VisitorDetailUiState> = observeSavedIdsUseCase()
        .map { savedIds ->
            VisitorDetailUiState(
                stat = stat,
                isSaved = stat.id in savedIds,
                maxVisits = maxVisits
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = VisitorDetailUiState(
                stat = stat,
                isSaved = savedStateHandle.get<Boolean>(ARG_INITIAL_SAVED) ?: false,
                maxVisits = maxVisits
            )
        )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun onSaveClicked() {
        viewModelScope.launch {
            val labelName = ValueFormatter.formatText(stat.label)
            when (saveVisitorStatUseCase(stat)) {
                SaveResult.Saved -> {
                    _messages.emit("\"$labelName\" disimpan ke database lokal.")
                }

                SaveResult.AlreadySaved -> {
                    _messages.emit("\"$labelName\" sudah tersimpan sebelumnya.")
                }
            }
        }
    }

    companion object {
        const val ARG_STAT_ID = "arg_stat_id"
        const val ARG_RAW_ID = "arg_raw_id"
        const val ARG_DATE = "arg_date"
        const val ARG_LABEL = "arg_label"
        const val ARG_NB_VISITS = "arg_nb_visits"
        const val ARG_NB_UNIQ_VISITORS = "arg_nb_uniq_visitors"
        const val ARG_NB_ACTIONS = "arg_nb_actions"
        const val ARG_AVG_TIME_ON_PAGE = "arg_avg_time_on_page"
        const val ARG_DESCRIPTION = "arg_description"
        const val ARG_MAX_VISITS = "arg_max_visits"
        const val ARG_INITIAL_SAVED = "arg_initial_saved"
    }
}
