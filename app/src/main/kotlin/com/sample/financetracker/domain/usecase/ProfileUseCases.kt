package com.sample.financetracker.domain.usecase

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.core.common.suspendRunCatching
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

private val EmailPattern = Regex("""^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")
const val MAX_NAME_LENGTH = 40

class ObserveProfileUseCase @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<UserProfile> = settings.profile
}

class ObserveThemeModeUseCase @Inject constructor(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<ThemeMode> = settings.themeMode
}

class SetThemeModeUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode): Result<Unit> = suspendRunCatching {
        settings.setThemeMode(mode)
    }
}

class SaveProfileUseCase @Inject constructor(private val settings: SettingsRepository) {
    suspend operator fun invoke(name: String, email: String): Result<Unit> = suspendRunCatching {
        val cleanName = name.trim().replace(Regex("\\s+"), " ")
        val cleanEmail = email.trim()
        if (cleanName.isEmpty()) throw AppError.Validation("Enter your name.")
        if (cleanName.length > MAX_NAME_LENGTH) throw AppError.Validation("Name can be at most $MAX_NAME_LENGTH characters.")
        if (cleanEmail.isNotEmpty() && !EmailPattern.matches(cleanEmail)) throw AppError.Validation("Enter a valid email address.")
        settings.setProfile(UserProfile(cleanName, cleanEmail))
    }
}
