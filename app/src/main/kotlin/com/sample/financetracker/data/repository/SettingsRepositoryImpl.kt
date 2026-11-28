package com.sample.financetracker.data.repository

import com.sample.financetracker.core.common.toAppError
import com.sample.financetracker.data.local.datastore.UserPreferencesDataSource
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlin.coroutines.cancellation.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val source: UserPreferencesDataSource,
) : SettingsRepository {
    override val userName: Flow<String> = source.userName.catch { throw it.toAppError() }
    override val profile: Flow<UserProfile> = source.profile.catch { throw it.toAppError() }
    override val themeMode: Flow<ThemeMode> = source.themeMode.catch { throw it.toAppError() }
    override val monthlyBudgetPaise: Flow<Long> = source.monthlyBudgetPaise.catch { throw it.toAppError() }

    override suspend fun setMonthlyBudget(paise: Long) = guarded { source.setMonthlyBudget(paise) }

    override suspend fun setProfile(profile: UserProfile) = guarded { source.setProfile(profile) }

    override suspend fun setThemeMode(mode: ThemeMode) = guarded { source.setThemeMode(mode) }

    private suspend inline fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            throw e.toAppError()
        }
    }
}
