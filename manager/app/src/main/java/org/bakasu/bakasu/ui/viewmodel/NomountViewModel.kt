package org.bakasu.bakasu.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bakasu.bakasu.data.packageinfo.SuperUserRepository
import org.bakasu.bakasu.domain.model.MountBackendMode
import org.bakasu.bakasu.domain.model.MountBackendStatus
import org.bakasu.bakasu.domain.model.NomountStatus
import org.bakasu.bakasu.domain.model.SuperUserState
import org.bakasu.bakasu.domain.usecase.ClearNomountRulesUseCase
import org.bakasu.bakasu.domain.usecase.GetMountBackendStatusUseCase
import org.bakasu.bakasu.domain.usecase.GetNomountStatusUseCase
import org.bakasu.bakasu.domain.usecase.HotLoadNomountModuleUseCase
import org.bakasu.bakasu.domain.usecase.HotUnloadNomountModuleUseCase
import org.bakasu.bakasu.domain.usecase.InjectNomountRulesUseCase
import org.bakasu.bakasu.domain.usecase.RefreshInstalledModulesUseCase
import org.bakasu.bakasu.domain.usecase.RefreshSuperUsersUseCase
import org.bakasu.bakasu.domain.usecase.SetMountBackendModeUseCase
import org.bakasu.bakasu.domain.usecase.SetNomountExcludedUidsUseCase
import org.bakasu.bakasu.domain.usecase.SetNomountIsolatedBlockedUseCase

data class NomountUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isOperating: Boolean = false,
    val mountStatus: MountBackendStatus = MountBackendStatus(),
    val nomountStatus: NomountStatus = NomountStatus(),
    val loadError: String? = null,
)

sealed interface NomountUiEvent {
    data class Info(val message: String) : NomountUiEvent
    data class Error(val message: String) : NomountUiEvent
}

class NomountViewModel(
    private val getMountBackendStatus: GetMountBackendStatusUseCase,
    private val setMountBackendMode: SetMountBackendModeUseCase,
    private val getNomountStatus: GetNomountStatusUseCase,
    private val injectNomountRules: InjectNomountRulesUseCase,
    private val clearNomountRules: ClearNomountRulesUseCase,
    private val hotLoadNomountModule: HotLoadNomountModuleUseCase,
    private val hotUnloadNomountModule: HotUnloadNomountModuleUseCase,
    private val setNomountExcludedUids: SetNomountExcludedUidsUseCase,
    private val setNomountIsolatedBlocked: SetNomountIsolatedBlockedUseCase,
    private val refreshInstalledModules: RefreshInstalledModulesUseCase,
    private val superUserRepository: SuperUserRepository,
    private val refreshSuperUsers: RefreshSuperUsersUseCase,
) : ViewModel() {
    private val mutableUiState = MutableStateFlow(NomountUiState())
    val uiState: StateFlow<NomountUiState> = mutableUiState.asStateFlow()

    val superUserState: StateFlow<SuperUserState> = superUserRepository.state

    private val mutableEvents = MutableSharedFlow<NomountUiEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<NomountUiEvent> = mutableEvents.asSharedFlow()

    fun refresh(showIndicator: Boolean = false) {
        viewModelScope.launch {
            mutableUiState.update {
                it.copy(
                    isLoading = it.isLoading && !showIndicator,
                    isRefreshing = showIndicator,
                )
            }
            val mountDeferred = async { getMountBackendStatus() }
            val nomountDeferred = async { getNomountStatus() }
            val mountRes = mountDeferred.await()
            val nomountRes = nomountDeferred.await()
            val err = mountRes.exceptionOrNull()?.message ?: nomountRes.exceptionOrNull()?.message
            mutableUiState.update { current ->
                current.copy(
                    isLoading = false,
                    isRefreshing = false,
                    mountStatus = mountRes.getOrDefault(current.mountStatus),
                    nomountStatus = nomountRes.getOrDefault(current.nomountStatus),
                    loadError = err,
                )
            }
        }
    }

    fun ensureAppsLoaded() {
        if (superUserRepository.state.value.groups.isEmpty()) {
            viewModelScope.launch {
                refreshSuperUsers()
            }
        }
    }

    fun setMountMode(mode: MountBackendMode, onSuccessMessage: String) {
        runOperation {
            setMountBackendMode(mode)
                .onSuccess { updated ->
                    mutableUiState.update { it.copy(mountStatus = updated) }
                    refreshInstalledModules(manual = false, checkUpdates = false)
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(NomountUiEvent.Info(onSuccessMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun inject(formatMessage: (Int, Int) -> String) {
        runOperation {
            injectNomountRules()
                .onSuccess { summary ->
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(
                        NomountUiEvent.Info(formatMessage(summary.rulesApplied, summary.rulesSkipped)),
                    )
                }
                .onFailure { emitError(it) }
        }
    }

    fun clear(successMessage: String) {
        runOperation {
            clearNomountRules()
                .onSuccess {
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(NomountUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun hotLoad(moduleId: String, formatMessage: (Int) -> String) {
        runOperation {
            hotLoadNomountModule(moduleId)
                .onSuccess { applied ->
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(NomountUiEvent.Info(formatMessage(applied)))
                }
                .onFailure { emitError(it) }
        }
    }

    fun hotUnload(moduleId: String, formatMessage: (Int) -> String) {
        runOperation {
            hotUnloadNomountModule(moduleId)
                .onSuccess { removed ->
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(NomountUiEvent.Info(formatMessage(removed)))
                }
                .onFailure { emitError(it) }
        }
    }

    fun saveExcludedUids(uids: Collection<Int>, successMessage: String) {
        runOperation {
            setNomountExcludedUids(uids)
                .onSuccess {
                    refresh(showIndicator = false)
                    mutableEvents.tryEmit(NomountUiEvent.Info(successMessage))
                }
                .onFailure { emitError(it) }
        }
    }

    fun setIsolatedBlocked(blocked: Boolean) {
        runOperation {
            setNomountIsolatedBlocked(blocked)
                .onSuccess {
                    refresh(showIndicator = false)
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
        mutableEvents.tryEmit(NomountUiEvent.Error(error.message ?: error.toString()))
    }
}
