package com.sample.financetracker.feature.profile

import com.sample.financetracker.domain.model.ThemeMode

data class ProfileUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val email: String = "",
    val themeMode: ThemeMode = ThemeMode.System,
    val error: String? = null,
)

data class ProfileEditUiState(val isSaving: Boolean = false, val error: String? = null)
