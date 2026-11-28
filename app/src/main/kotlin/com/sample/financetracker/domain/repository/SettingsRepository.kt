package com.sample.financetracker.domain.repository

import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val userName: Flow<String>
    val profile: Flow<UserProfile>
    val themeMode: Flow<ThemeMode>
    val monthlyBudgetPaise: Flow<Long>

    suspend fun setMonthlyBudget(paise: Long)
    suspend fun setProfile(profile: UserProfile)
    suspend fun setThemeMode(mode: ThemeMode)
}
