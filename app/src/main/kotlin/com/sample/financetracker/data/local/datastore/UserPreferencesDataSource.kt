package com.sample.financetracker.data.local.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

const val DEFAULT_USER_NAME = "Priya Sharma"
const val DEFAULT_MONTHLY_BUDGET_PAISE = 5_000_000L

class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val userName: Flow<String> = dataStore.data.map { it[USER_NAME] ?: DEFAULT_USER_NAME }.distinctUntilChanged()
    val profile: Flow<UserProfile> = dataStore.data
        .map { UserProfile(it[USER_NAME] ?: DEFAULT_USER_NAME, it[USER_EMAIL].orEmpty()) }
        .distinctUntilChanged()
    val themeMode: Flow<ThemeMode> = dataStore.data
        .map { prefs -> ThemeMode.entries.firstOrNull { it.name == prefs[THEME_MODE] } ?: ThemeMode.System }
        .distinctUntilChanged()
    val monthlyBudgetPaise: Flow<Long> = dataStore.data.map { it[MONTHLY_BUDGET] ?: DEFAULT_MONTHLY_BUDGET_PAISE }

    suspend fun setMonthlyBudget(paise: Long) {
        dataStore.edit { it[MONTHLY_BUDGET] = paise }
    }

    suspend fun setProfile(profile: UserProfile) {
        dataStore.edit {
            it[USER_NAME] = profile.name
            it[USER_EMAIL] = profile.email
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[THEME_MODE] = mode.name }
    }

    private companion object {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget_paise")
    }
}
