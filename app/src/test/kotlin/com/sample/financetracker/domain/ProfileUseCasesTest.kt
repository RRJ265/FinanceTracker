package com.sample.financetracker.domain

import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.model.UserProfile
import com.sample.financetracker.domain.usecase.SaveProfileUseCase
import com.sample.financetracker.domain.usecase.SetThemeModeUseCase
import com.sample.financetracker.testing.FakeSettings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileUseCasesTest {
    private val settings = FakeSettings()
    private val save = SaveProfileUseCase(settings)

    @Test
    fun savesTrimmedProfile() = runTest {
        assertTrue(save("  Priya   Sharma ", " priya@fintech.dev ").isSuccess)
        assertEquals(UserProfile("Priya Sharma", "priya@fintech.dev"), settings.profileState.value)
    }

    @Test
    fun allowsEmptyEmail() = runTest {
        assertTrue(save("Priya", "").isSuccess)
    }

    @Test
    fun rejectsBlankName() = runTest {
        assertTrue(save("   ", "a@b.co").exceptionOrNull() is AppError.Validation)
        assertEquals("Priya", settings.profileState.value.name)
    }

    @Test
    fun rejectsInvalidEmail() = runTest {
        assertTrue(save("Priya", "not-an-email").exceptionOrNull() is AppError.Validation)
    }

    @Test
    fun persistsThemeMode() = runTest {
        SetThemeModeUseCase(settings)(ThemeMode.Dark)
        assertEquals(ThemeMode.Dark, settings.theme.value)
    }
}
