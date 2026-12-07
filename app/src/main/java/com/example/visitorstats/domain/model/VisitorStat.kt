package com.example.visitorstats.domain.model

data class VisitorStat(
    val id: Int,
    val rawId: Int? = id,
    val date: String?,
    val label: String?,
    val nbVisits: Int?,
    val nbUniqVisitors: Int?,
    val nbActions: Int?,
    val avgTimeOnPage: Int?,
    val description: String?
)
