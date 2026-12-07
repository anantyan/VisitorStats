package com.example.visitorstats.presentation.list

import com.example.visitorstats.domain.model.VisitorStat

data class VisitorListItemUi(
    val stat: VisitorStat,
    val isSaved: Boolean,
    val maxVisits: Int
)
