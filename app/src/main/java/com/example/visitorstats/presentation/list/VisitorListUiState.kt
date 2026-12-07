package com.example.visitorstats.presentation.list

sealed interface VisitorListUiState {
    data object Loading : VisitorListUiState
    data object Empty : VisitorListUiState
    data class Error(val message: String) : VisitorListUiState
    data class Success(
        val items: List<VisitorListItemUi>,
        val totalVisits: Int,
        val savedCount: Int,
        val totalCount: Int
    ) : VisitorListUiState
}
