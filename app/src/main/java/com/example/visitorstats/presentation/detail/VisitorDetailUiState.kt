package com.example.visitorstats.presentation.detail

import com.example.visitorstats.domain.model.VisitorStat

data class VisitorDetailUiState(
    val stat: VisitorStat,
    val isSaved: Boolean,
    val maxVisits: Int
)
