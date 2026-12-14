package org.bakasu.bakasu.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.data.zygisk.FolkZygiskRepository
import org.bakasu.bakasu.domain.model.FolkZygiskAction
import org.bakasu.bakasu.domain.model.FolkZygiskStatus

@Immutable
data class FolkZygiskUiState(
    val status: FolkZygiskStatus? = null,
    val checkedAtMillis: Long? = null,
    val busy: Boolean = false,
    val readError: Boolean = false,
    val messageRes: Int? = null,
) {
    val canToggle: Boolean
        get() {
            val s = status ?: return false
            return s.enabled || (s.engineAvailable && !s.startupBlocked && s.enableBlockers.isEmpty() && s.externalProviders.isEmpty())
        }

    val actions: List<FolkZygiskAction>
        get() {
            val s = status ?: return emptyList()
            return buildList {
                if (s.startupBlocked) {
                    if (s.externalProviders.isEmpty() && (s.engineAvailable || s.canInstall)) {
                        add(FolkZygiskAction.Recover)
                    }
                    add(FolkZygiskAction.Reset)
                }
                if (s.canInstall && s.runtimeAbis.isEmpty() && (!s.engineAvailable || s.matchesAssets == false)) {
                    add(FolkZygiskAction.Install)
                }
            }
        }
}

class FolkZygiskViewModel(
    private val folkZygiskRepository: FolkZygiskRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(FolkZygiskUiState())
    val uiState: StateFlow<FolkZygiskUiState> = mutableState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, messageRes = null) }
            val result = folkZygiskRepository.getStatus()
            mutableState.update {
                it.copy(
                    status = result.getOrNull() ?: it.status,
                    checkedAtMillis = System.currentTimeMillis(),
                    busy = false,
                    readError = result.isFailure,
                )
            }
        }
    }

    fun apply(action: FolkZygiskAction) {
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, messageRes = null) }
            val result = folkZygiskRepository.performAction(action)
            val fresh = result.getOrNull()
            mutableState.update {
                it.copy(
                    status = fresh ?: it.status,
                    checkedAtMillis = System.currentTimeMillis(),
                    busy = false,
                    readError = result.isFailure && it.status == null,
                    messageRes = when {
                        result.isFailure -> R.string.folkzygisk_write_failed
                        fresh?.pendingRestart == true || fresh?.rebootRequired == true -> R.string.folkzygisk_reboot_required
                        else -> R.string.folkzygisk_saved
                    },
                )
            }
        }
    }
}
