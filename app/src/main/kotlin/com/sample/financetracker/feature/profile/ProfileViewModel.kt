package com.sample.financetracker.feature.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.core.common.toAppError
import com.sample.financetracker.core.ui.UiMessage
import com.sample.financetracker.domain.model.ThemeMode
import com.sample.financetracker.domain.usecase.ObserveProfileUseCase
import com.sample.financetracker.domain.usecase.ObserveThemeModeUseCase
import com.sample.financetracker.domain.usecase.SaveProfileUseCase
import com.sample.financetracker.domain.usecase.SetThemeModeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    observeProfile: ObserveProfileUseCase,
    observeThemeMode: ObserveThemeModeUseCase,
    private val saveProfile: SaveProfileUseCase,
    private val setThemeMode: SetThemeModeUseCase,
) : ViewModel() {
    private val retryCount = MutableStateFlow(0)
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    private val savedChannel = Channel<Unit>(Channel.CONFLATED)
    private val _editState = MutableStateFlow(ProfileEditUiState())

    val messages: Flow<UiMessage> = messageChannel.receiveAsFlow()
    val saved: Flow<Unit> = savedChannel.receiveAsFlow()
    val editState: StateFlow<ProfileEditUiState> = _editState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ProfileUiState> = retryCount
        .flatMapLatest {
            combine(observeProfile(), observeThemeMode()) { profile, theme ->
                ProfileUiState(isLoading = false, name = profile.name, email = profile.email, themeMode = theme)
            }.catch { emit(ProfileUiState(isLoading = false, error = it.toAppError().message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ProfileUiState())

    fun retry() = retryCount.update { it + 1 }

    fun selectTheme(mode: ThemeMode) {
        viewModelScope.launch {
            setThemeMode(mode).onFailure { messageChannel.send(UiMessage(report("change theme", it))) }
        }
    }

    fun save(name: String, email: String) {
        if (_editState.value.isSaving) return
        _editState.value = ProfileEditUiState(isSaving = true)
        viewModelScope.launch {
            saveProfile(name, email)
                .onSuccess {
                    _editState.value = ProfileEditUiState()
                    savedChannel.send(Unit)
                    messageChannel.send(UiMessage("Profile updated"))
                }
                .onFailure { _editState.value = ProfileEditUiState(error = report("save profile", it)) }
        }
    }

    fun clearEditError() = _editState.update { it.copy(error = null) }

    private fun report(action: String, error: Throwable): String {
        val appError = error.toAppError()
        if (appError !is AppError.Validation) Log.e(TAG, "Failed to $action", error)
        return appError.message.orEmpty()
    }

    private companion object {
        const val TAG = "ProfileViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
