package com.dev.qros.model

data class SummaryScreenState(
    val isCheckListActive: Boolean = false,
    val checkedItems: Set<Int> = emptySet(),
    val scanHistory: List<Scan> = emptyList()
)
