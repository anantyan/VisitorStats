package com.example.visitorstats.presentation.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.usecase.GetVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.ObserveSavedIdsUseCase
import com.example.visitorstats.domain.usecase.ReloadVisitorStatsUseCase
import com.example.visitorstats.domain.usecase.SaveVisitorStatUseCase
import com.example.visitorstats.domain.util.ValueFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VisitorListViewModel @Inject constructor(
    private val getVisitorStatsUseCase: GetVisitorStatsUseCase,
    private val observeSavedIdsUseCase: ObserveSavedIdsUseCase,
    private val saveVisitorStatUseCase: SaveVisitorStatUseCase,
    private val reloadVisitorStatsUseCase: ReloadVisitorStatsUseCase
) : ViewModel() {

    private sealed interface RemoteLoadState {
        data object Loading : RemoteLoadState
        data class Loaded(val stats: List<VisitorStat>) : RemoteLoadState
        data class Failed(val message: String) : RemoteLoadState
    }

    private val _remoteState = MutableStateFlow<RemoteLoadState>(RemoteLoadState.Loading)

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _events = MutableSharedFlow<VisitorListEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<VisitorListEvent> = _events.asSharedFlow()

    val uiState: StateFlow<VisitorListUiState> = combine(
        _remoteState,
        observeSavedIdsUseCase()
    ) { remote, savedIds ->
        when (remote) {
            RemoteLoadState.Loading -> VisitorListUiState.Loading
            is RemoteLoadState.Failed -> VisitorListUiState.Error(remote.message)
            is RemoteLoadState.Loaded -> {
                if (remote.stats.isEmpty()) {
                    VisitorListUiState.Empty
                } else {
                    val maxVisits = remote.stats.maxOfOrNull { it.nbVisits ?: 0 }?.coerceAtLeast(1) ?: 1
                    val uiItems = remote.stats.map { stat ->
                        VisitorListItemUi(
                            stat = stat,
                            isSaved = stat.id in savedIds,
                            maxVisits = maxVisits
                        )
                    }
                    val totalVisits = remote.stats.sumOf { it.nbVisits ?: 0 }
                    val savedCount = uiItems.count { it.isSaved }
                    VisitorListUiState.Success(
                        items = uiItems,
                        totalVisits = totalVisits,
                        savedCount = savedCount,
                        totalCount = uiItems.size
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = VisitorListUiState.Loading
    )

    init {
        loadStats()
    }

    fun loadStats() {
        viewModelScope.launch {
            _remoteState.value = RemoteLoadState.Loading
            when (val result = getVisitorStatsUseCase()) {
                is AppResult.Success -> {
                    _remoteState.value = RemoteLoadState.Loaded(result.data)
                    _events.emit(VisitorListEvent.TriggerListEntranceAnimation)
                }

                is AppResult.Error -> {
                    _remoteState.value = RemoteLoadState.Failed(result.message)
                }
            }
        }
    }

    fun refreshWithoutClearing() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                when (val result = getVisitorStatsUseCase()) {
                    is AppResult.Success -> {
                        _remoteState.value = RemoteLoadState.Loaded(result.data)
                    }

                    is AppResult.Error -> {
                        if (_remoteState.value is RemoteLoadState.Loaded) {
                            _events.emit(VisitorListEvent.ShowMessage(result.message))
                        } else {
                            _remoteState.value = RemoteLoadState.Failed(result.message)
                        }
                    }
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun onSaveClicked(stat: VisitorStat) {
        viewModelScope.launch {
            val labelName = ValueFormatter.formatText(stat.label)
            when (saveVisitorStatUseCase(stat)) {
                SaveResult.Saved -> {
                    _events.emit(
                        VisitorListEvent.ShowMessage(
                            "\"$labelName\" disimpan ke database lokal."
                        )
                    )
                }

                SaveResult.AlreadySaved -> {
                    _events.emit(
                        VisitorListEvent.ShowMessage(
                            "\"$labelName\" sudah tersimpan sebelumnya."
                        )
                    )
                }
            }
        }
    }

    fun onReloadClicked() {
        viewModelScope.launch {
            _remoteState.value = RemoteLoadState.Loading
            when (val result = reloadVisitorStatsUseCase()) {
                is AppResult.Success -> {
                    _remoteState.value = RemoteLoadState.Loaded(result.data)
                    _events.emit(VisitorListEvent.TriggerListEntranceAnimation)
                    _events.emit(
                        VisitorListEvent.ShowMessage(
                            "Data lokal dibersihkan dan ${result.data.size} statistik dimuat ulang."
                        )
                    )
                }

                is AppResult.Error -> {
                    _remoteState.value = RemoteLoadState.Failed(result.message)
                    _events.emit(
                        VisitorListEvent.ShowMessage(
                            "Data lokal dibersihkan, namun gagal mengambil data: ${result.message}"
                        )
                    )
                }
            }
        }
    }
}
