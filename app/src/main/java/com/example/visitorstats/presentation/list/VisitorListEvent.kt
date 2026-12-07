package com.example.visitorstats.presentation.list

sealed interface VisitorListEvent {
    data class ShowMessage(val message: String) : VisitorListEvent
    data object TriggerListEntranceAnimation : VisitorListEvent
}
