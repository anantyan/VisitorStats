package com.example.visitorstats.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_visitor_stats")
data class SavedVisitorStatEntity(
    @PrimaryKey
    val id: Int,
    @ColumnInfo(name = "raw_id")
    val rawId: Int?,
    val date: String?,
    val label: String?,
    @ColumnInfo(name = "nb_visits")
    val nbVisits: Int?,
    @ColumnInfo(name = "nb_uniq_visitors")
    val nbUniqVisitors: Int?,
    @ColumnInfo(name = "nb_actions")
    val nbActions: Int?,
    @ColumnInfo(name = "avg_time_on_page")
    val avgTimeOnPage: Int?,
    val description: String?,
    @ColumnInfo(name = "saved_at")
    val savedAt: Long = System.currentTimeMillis()
)
