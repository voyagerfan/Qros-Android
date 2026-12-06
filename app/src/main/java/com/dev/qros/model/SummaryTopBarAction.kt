package com.dev.qros.model

import java.util.SortedMap

sealed interface SummaryTopBarAction {
    // Icon taps (triggers pop-out / dropdown / toggle)
    data object FavoriteClicked : SummaryTopBarAction
    data object ShareClicked : SummaryTopBarAction
    data object SearchIconClicked : SummaryTopBarAction
    data object FilterIconClicked : SummaryTopBarAction

    // Data inputs (sent while the search bar or filter dropdown is open)
    data class SearchQueryChanged(val query: String) : SummaryTopBarAction
    data class FilterSelected(val filterType: SortOrder) : SummaryTopBarAction
}

enum class SortOrder {
    CHRONOLOGICAL,
    REVERSED_CHRONOLOGICAL,
    ALPHABETICAL,
    REVERSED_ALPHABETICAL,
    NONE
}