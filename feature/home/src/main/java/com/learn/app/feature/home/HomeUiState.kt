package com.learn.app.feature.home

import com.learn.app.core.model.Child

data class HomeUiState(
    val children: List<Child> = emptyList(),
    val selectedChildName: String = "",
    val showSwitcher: Boolean = false,
    val showLogoutConfirm: Boolean = false,
    val selectedTab: HomeTab = HomeTab.DAILY,
    val errorMessage: String? = null,
    val activeTaskCount: Int = 0,
)

enum class HomeTab { DAILY, TASKS, SUMMARY }
