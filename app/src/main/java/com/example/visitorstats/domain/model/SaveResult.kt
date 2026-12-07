package com.example.visitorstats.domain.model

sealed interface SaveResult {
    data object Saved : SaveResult
    data object AlreadySaved : SaveResult
}
