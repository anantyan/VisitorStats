package com.example.visitorstats.domain.repository

import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import kotlinx.coroutines.flow.Flow

interface VisitorStatRepository {
    suspend fun fetchVisitorStats(): AppResult<List<VisitorStat>>
    fun observeSavedIds(): Flow<Set<Int>>
    suspend fun saveVisitorStat(stat: VisitorStat): SaveResult
    suspend fun clearAllSavedStats()
}
