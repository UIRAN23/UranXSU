package org.bakasu.bakasu.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bakasu.bakasu.domain.model.FolkZygiskStatus
import org.bakasu.bakasu.domain.usecase.GetFolkZygiskStatusUseCase
import org.bakasu.bakasu.domain.usecase.InstallFolkZygiskEngineUseCase
import org.bakasu.bakasu.domain.usecase.RecoverFolkZygiskUseCase
import org.bakasu.bakasu.domain.usecase.ResetFolkZygiskFailuresUseCase
import org.bakasu.bakasu.domain.usecase.SetFolkZygiskEnabledUseCase

data class FolkZygiskUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOperating: Boolean = false,
    val status: FolkZygiskStatus = FolkZygiskStatus(),
    val loadError: String? = null,
)

sealed interface FolkZygiskUiEvent {
    data class Info(val message: String) : FolkZygiskUiEvent
    data class Error(val message: String) : FolkZygiskUiEvent
}

class FolkZygiskViewModel(
    private val getStatus: GetFolkZygiskStatusUseCase,
    private val setEnabled: SetFolkZygiskEnabledUseCase,
    private val resetFailures: ResetFolkZygiskFailuresUseCase,
    private val recover: RecoverFolkZygiskUseCase,
    private val installEngine: InstallFolkZygiskEngineUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(FolkZygiskUiState())
    val uiState: StateFlow<FolkZygiskUiState> = mutableUiState.asStateFlow()

    private val mutableEvents = MutableSharedFlow<FolkZygiskUiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<FolkZygiskUiEvent> = mutableEvents.asSharedFlow()

    fun refresh(showIndicator: Boolean = false) {
        viewModelScope.launch {
            mutableUiState.update {
                it.copy(
                    isLoading = it.isLoading && !showIndicator,
                    isRefreshing = showIndicator,
                )
            }
            getStatus()
                .onSuccess { status ->
                    mutableUiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            status = status,
                            loadError = null,
                        )
                    }
                }
                .onFailure { error ->
                    mutableUiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            loadError = error.message ?: error.toString(),
                        )
                    }
                }
        }
    }

    fun toggleEnabled(enabled: Boolean, successMessage: String) {
        runOperation {
            setEnabled(enabled)
                .onSuccess { status ->
                    mutableUiState.update { it.copy(status = status, loadError = null) }
                    mutableEvents.tryEmit(FolkZygiskUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun installEngine(successMessage: String) {
        runOperation {
            installEngine.invoke()
                .onSuccess { status ->
                    mutableUiState.update { it.copy(status = status, loadError = null) }
                    mutableEvents.tryEmit(FolkZygiskUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun recover(successMessage: String) {
        runOperation {
            recover.invoke()
                .onSuccess { status ->
                    mutableUiState.update { it.copy(status = status, loadError = null) }
                    mutableEvents.tryEmit(FolkZygiskUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun resetFailures(successMessage: String) {
        runOperation {
            resetFailures.invoke()
                .onSuccess { status ->
                    mutableUiState.update { it.copy(status = status, loadError = null) }
                    mutableEvents.tryEmit(FolkZygiskUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    private fun runOperation(block: suspend () -> Unit) {
        viewModelScope.launch {
            mutableUiState.update { it.copy(isOperating = true) }
            try {
                block()
            } finally {
                mutableUiState.update { it.copy(isOperating = false) }
            }
        }
    }

    private fun emitError(error: Throwable) {
        mutableEvents.tryEmit(FolkZygiskUiEvent.Error(error.message ?: error.toString()))
    }
}
