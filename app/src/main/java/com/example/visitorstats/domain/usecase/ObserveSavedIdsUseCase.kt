package com.example.visitorstats.domain.usecase

import com.example.visitorstats.domain.repository.VisitorStatRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveSavedIdsUseCase @Inject constructor(
    private val repository: VisitorStatRepository
) {
    operator fun invoke(): Flow<Set<Int>> {
        return repository.observeSavedIds()
    }
}
