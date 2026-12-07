package com.example.visitorstats.data.mapper

import com.example.visitorstats.data.local.entity.SavedVisitorStatEntity
import com.example.visitorstats.data.remote.dto.VisitorStatDto
import com.example.visitorstats.domain.model.VisitorStat

fun VisitorStatDto.toDomain(fallbackIndex: Int): VisitorStat {
    return VisitorStat(
        id = id ?: -(fallbackIndex + 1),
        rawId = id,
        date = date,
        label = label,
        nbVisits = nbVisits,
        nbUniqVisitors = nbUniqVisitors,
        nbActions = nbActions,
        avgTimeOnPage = avgTimeOnPage,
        description = description
    )
}

fun VisitorStat.toEntity(): SavedVisitorStatEntity {
    return SavedVisitorStatEntity(
        id = id,
        rawId = rawId,
        date = date,
        label = label,
        nbVisits = nbVisits,
        nbUniqVisitors = nbUniqVisitors,
        nbActions = nbActions,
        avgTimeOnPage = avgTimeOnPage,
        description = description
    )
}

fun SavedVisitorStatEntity.toDomain(): VisitorStat {
    return VisitorStat(
        id = id,
        rawId = rawId,
        date = date,
        label = label,
        nbVisits = nbVisits,
        nbUniqVisitors = nbUniqVisitors,
        nbActions = nbActions,
        avgTimeOnPage = avgTimeOnPage,
        description = description
    )
}
