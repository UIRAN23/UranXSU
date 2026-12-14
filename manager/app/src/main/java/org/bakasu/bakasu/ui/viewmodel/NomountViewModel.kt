package org.bakasu.bakasu.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.Natives
import org.bakasu.bakasu.data.mount.MountModeRepository
import org.bakasu.bakasu.data.packageinfo.SuperUserRepository
import org.bakasu.bakasu.domain.model.MountMode
import org.bakasu.bakasu.domain.model.MountModeStatus
import org.bakasu.bakasu.domain.model.MountProvider
import org.bakasu.bakasu.domain.model.NomountExclusionApp
import org.bakasu.bakasu.domain.model.NomountStatus
import org.bakasu.bakasu.domain.usecase.RefreshSuperUsersUseCase

@Immutable
data class NomountUiState(
    val isLoading: Boolean = true,
    val isWriting: Boolean = false,
    val status: NomountStatus? = null,
    val mountStatus: MountModeStatus? = null,
    val rulesJsonPreview: String = "",
    val readError: Boolean = false,
    val actionError: Boolean = false,
    val exclusionsSaved: Boolean = false,
    val apps: List<NomountExclusionApp> = emptyList(),
    val appsLoading: Boolean = false,
    val showSystemApps: Boolean = false,
)

class NomountViewModel(
    private val application: Application,
    private val mountModeRepository: MountModeRepository,
    private val superUserRepository: SuperUserRepository,
    private val refreshSuperUsers: RefreshSuperUsersUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(NomountUiState())
    val uiState: StateFlow<NomountUiState> = mutableState.asStateFlow()
    private var appsJob: Job? = null

    init {
        refresh()
    }

    fun shouldShowSetup(): Boolean {
        val status = mutableState.value.status ?: return false
        val mount = mutableState.value.mountStatus ?: return false
        return status.deferredTo == null &&
            (
                mount.configuredMode != MountMode.NOMOUNT ||
                    (mount.bootProvider != null && mount.bootProvider != MountProvider.NOMOUNT)
                )
    }

    fun refresh() {
        if (mutableState.value.isWriting) return
        mutableState.update { it.copy(isLoading = true, actionError = false) }
        viewModelScope.launch {
            refreshStatuses()
        }
    }

    fun enableNomount() = runAction {
        mountModeRepository.setMountMode(MountMode.NOMOUNT)
    }

    fun injectRules() = runAction { mountModeRepository.injectNomountRules() }

    fun clearRules() = runAction { mountModeRepository.clearNomountRules() }

    fun clearEverything() = runAction { mountModeRepository.clearNomountEverything() }

    fun setIsolated(enabled: Boolean) = runAction { mountModeRepository.setNomountIsolated(enabled) }

    fun hotLoad(id: String) = runAction { mountModeRepository.hotLoadNomountModule(id) }

    fun hotUnload(id: String) = runAction { mountModeRepository.hotUnloadNomountModule(id) }

    fun setSkip(id: String, skip: Boolean) = runAction {
        mountModeRepository.setModuleSkipMount(id, skip).also { result ->
            if (result.isSuccess) mountModeRepository.injectNomountRules()
        }
    }

    fun loadRulesPreview() {
        viewModelScope.launch {
            val rules = mountModeRepository.listNomountRulesJson().getOrDefault("")
            mutableState.update { it.copy(rulesJsonPreview = rules) }
        }
    }

    fun setShowSystemApps(show: Boolean) {
        mutableState.update { it.copy(showSystemApps = show) }
    }

    fun loadApps(force: Boolean = false) {
        if (appsJob?.isActive == true) return
        if (!force && mutableState.value.apps.isNotEmpty()) return
        mutableState.update { it.copy(appsLoading = true) }
        appsJob = viewModelScope.launch {
            val apps = runCatching { loadExclusionApps() }.getOrElse { emptyList() }
            mutableState.update {
                it.copy(
                    apps = if (apps.isNotEmpty()) apps else it.apps,
                    appsLoading = false,
                )
            }
        }
    }

    fun saveExclusions(uids: List<Int>) = runAction(savingExclusions = true) {
        mountModeRepository.setNomountUids(uids)
    }

    fun clearExclusions() = runAction { mountModeRepository.setNomountUids(emptyList()) }

    fun consumeExclusionsSaved() {
        mutableState.update { it.copy(exclusionsSaved = false) }
    }

    suspend fun profileExcludedUids(includeSystem: Boolean): List<Int> = withContext(Dispatchers.IO) {
        mutableState.value.apps
            .filter { app ->
                (includeSystem || !app.isSystem) &&
                    runCatching { Natives.uidShouldUmount(app.uid) }.getOrDefault(false)
            }
            .map { it.uid }
    }

    private suspend fun refreshStatuses(actionError: Boolean? = null) {
        val statusResult = mountModeRepository.getNomountStatus()
        val mountResult = mountModeRepository.getMountStatus()
        val rules = mountModeRepository.listNomountRulesJson().getOrDefault("")
        mutableState.update {
            it.copy(
                isLoading = false,
                isWriting = false,
                status = statusResult.getOrNull() ?: it.status,
                mountStatus = mountResult.getOrNull() ?: it.mountStatus,
                rulesJsonPreview = rules.ifBlank { it.rulesJsonPreview },
                readError = statusResult.isFailure,
                actionError = actionError ?: it.actionError,
            )
        }
    }

    private fun runAction(savingExclusions: Boolean = false, block: suspend () -> Result<Unit>) {
        if (mutableState.value.isWriting) return
        mutableState.update { it.copy(isWriting = true, actionError = false, exclusionsSaved = false) }
        viewModelScope.launch {
            val result = block()
            val refreshedStatus = mountModeRepository.getNomountStatus()
            val refreshedMount = mountModeRepository.getMountStatus()
            mutableState.update {
                it.copy(
                    isWriting = false,
                    actionError = result.isFailure,
                    exclusionsSaved = savingExclusions && result.isSuccess,
                    status = refreshedStatus.getOrNull() ?: it.status,
                    mountStatus = refreshedMount.getOrNull() ?: it.mountStatus,
                    readError = refreshedStatus.isFailure,
                )
            }
        }
    }

    private suspend fun loadExclusionApps(): List<NomountExclusionApp> = withContext(Dispatchers.IO) {
        if (!superUserRepository.state.value.hasLoaded) {
            refreshSuperUsers()
        }
        val state = superUserRepository.state.first { it.hasLoaded || it.groups.isNotEmpty() || it.loadFailure != null }
        val pm = application.packageManager
        state.groups.map { group ->
            val pkgInfo = runCatching { pm.getPackageInfo(group.primaryPackageName, 0) }.getOrNull()
            val main = group.mainApp
            NomountExclusionApp(
                uid = group.uid,
                label = if (group.apps.size > 1) "${main.label} (+${group.apps.size - 1})" else main.label,
                packageName = group.primaryPackageName,
                isSystem = group.apps.any { it.isSystem },
                packageInfo = pkgInfo,
                appCount = group.apps.size,
            )
        }.sortedBy { it.label.lowercase() }
    }
}
