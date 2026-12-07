package com.example.visitorstats.domain.usecase

import com.example.visitorstats.domain.model.SaveResult
import com.example.visitorstats.domain.model.VisitorStat
import com.example.visitorstats.domain.repository.VisitorStatRepository
import javax.inject.Inject

class SaveVisitorStatUseCase @Inject constructor(
    private val repository: VisitorStatRepository
) {
    suspend operator fun invoke(stat: VisitorStat): SaveResult {
        return repository.saveVisitorStat(stat)
    }
}
