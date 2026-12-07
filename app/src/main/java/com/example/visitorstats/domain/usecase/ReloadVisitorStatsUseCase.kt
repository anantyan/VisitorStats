package com.example.visitorstats.domain.usecase

import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.repository.VisitorStatRepository
import javax.inject.Inject

/**
 * Deletes all locally saved visitor statistics first, then fetches fresh data from the API.
 */
class ReloadVisitorStatsUseCase @Inject constructor(
    private val repository: VisitorStatRepository
) {
    suspend operator fun invoke(): AppResult<List<VisitorStat>> {
        repository.clearAllSavedStats()
        return repository.fetchVisitorStats()
    }
}
