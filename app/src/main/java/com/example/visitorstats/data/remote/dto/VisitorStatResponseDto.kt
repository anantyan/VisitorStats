package com.example.visitorstats.data.remote.dto

import com.google.gson.annotations.SerializedName

data class VisitorStatResponseDto(
    @SerializedName("status")
    val status: Boolean? = null,
    @SerializedName("message")
    val message: String? = null,
    @SerializedName("data")
    val data: List<VisitorStatDto?>? = null
)

data class VisitorStatDto(
    @SerializedName("id")
    val id: Int? = null,
    @SerializedName("date")
    val date: String? = null,
    @SerializedName("label")
    val label: String? = null,
    @SerializedName("nb_visits")
    val nbVisits: Int? = null,
    @SerializedName("nb_uniq_visitors")
    val nbUniqVisitors: Int? = null,
    @SerializedName("nb_actions")
    val nbActions: Int? = null,
    @SerializedName("avg_time_on_page")
    val avgTimeOnPage: Int? = null,
    @SerializedName("description")
    val description: String? = null
)
