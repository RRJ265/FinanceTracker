package com.sample.financetracker.feature.budget

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sample.financetracker.core.common.AppError
import com.sample.financetracker.core.common.DefaultDispatcher
import com.sample.financetracker.core.common.toAppError
import com.sample.financetracker.core.ui.UiMessage
import com.sample.financetracker.domain.model.BudgetTarget
import com.sample.financetracker.domain.usecase.ObserveBudgetOverviewUseCase
import com.sample.financetracker.domain.usecase.RemoveCategoryLimitUseCase
import com.sample.financetracker.domain.usecase.SaveBudgetLimitUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.YearMonth
import javax.inject.Inject

data class BudgetEditUiState(val isSaving: Boolean = false, val error: String? = null)

@HiltViewModel
class BudgetViewModel @Inject constructor(
    observeBudgetOverview: ObserveBudgetOverviewUseCase,
    private val saveBudgetLimit: SaveBudgetLimitUseCase,
    private val removeCategoryLimit: RemoveCategoryLimitUseCase,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())
    private val retryCount = MutableStateFlow(0)
    private val messageChannel = Channel<UiMessage>(Channel.BUFFERED)
    private val savedChannel = Channel<Unit>(Channel.CONFLATED)
    private val _editState = MutableStateFlow(BudgetEditUiState())

    val messages: Flow<UiMessage> = messageChannel.receiveAsFlow()
    val saved: Flow<Unit> = savedChannel.receiveAsFlow()
    val editState: StateFlow<BudgetEditUiState> = _editState.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<BudgetUiState> = retryCount
        .flatMapLatest {
            observeBudgetOverview(month)
                .map { buildBudgetUiState(it) }
                .flowOn(defaultDispatcher)
                .catch { emit(BudgetUiState(isLoading = false, error = it.toAppError().message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), BudgetUiState())

    fun selectMonth(value: YearMonth) {
        month.value = value
    }

    fun retry() = retryCount.update { it + 1 }

    fun save(target: BudgetTarget, limitPaise: Long?) {
        if (_editState.value.isSaving) return
        if (limitPaise == null) {
            _editState.value = BudgetEditUiState(error = "Enter a valid amount.")
            return
        }
        _editState.value = BudgetEditUiState(isSaving = true)
        viewModelScope.launch {
            saveBudgetLimit(target, limitPaise)
                .onSuccess {
                    _editState.value = BudgetEditUiState()
                    savedChannel.send(Unit)
                }
                .onFailure { _editState.value = BudgetEditUiState(error = report("save", it)) }
        }
    }

    fun remove(category: String) {
        if (_editState.value.isSaving) return
        _editState.value = BudgetEditUiState(isSaving = true)
        viewModelScope.launch {
            removeCategoryLimit(category)
                .onSuccess {
                    _editState.value = BudgetEditUiState()
                    savedChannel.send(Unit)
                    messageChannel.send(UiMessage("$category limit removed"))
                }
                .onFailure { _editState.value = BudgetEditUiState(error = report("remove", it)) }
        }
    }

    fun clearEditError() = _editState.update { it.copy(error = null) }

    private fun report(action: String, error: Throwable): String? {
        if (error !is AppError.Validation) Log.e(TAG, "Failed to $action budget", error)
        return error.toAppError().message
    }

    private companion object {
        const val TAG = "BudgetViewModel"
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
