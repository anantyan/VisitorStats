package com.example.visitorstats.domain.usecase

import com.example.visitorstats.domain.model.AppResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.repository.VisitorStatRepository
import javax.inject.Inject

class GetVisitorStatsUseCase @Inject constructor(
    private val repository: VisitorStatRepository
) {
    suspend operator fun invoke(): AppResult<List<VisitorStat>> {
        return repository.fetchVisitorStats()
    }
}
