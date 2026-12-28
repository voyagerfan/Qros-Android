package com.dev.qros.model

import com.dev.qros.ui.screens.summaryscreen.ToolBarTool

data class SummaryScreenState(
    val isCheckListActive: Boolean = false,
    val checkedItems: Set<Int> = emptySet(),
    val scanHistory: List<Scan> = emptyList(),
    val summaryTopBarUiState: SummaryTopBarUiState = SummaryTopBarUiState()
)

data class SummaryTopBarUiState(
    val isFavorite: Boolean = false,
    val isSearchExpanded: Boolean = false,
    val searchQuery: String = "",
    val isFilterMenuOpen: Boolean = false,
    val selectedFilter: SortOrder = SortOrder.NONE,
    val userSelectedIcon: ToolBarTool? = null,
    val lastIconSelected: ToolBarTool? = null
)
