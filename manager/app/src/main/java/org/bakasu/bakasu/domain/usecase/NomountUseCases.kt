package org.bakasu.bakasu.domain.usecase

import org.bakasu.bakasu.data.kernel.NomountRepository
import org.bakasu.bakasu.domain.model.MountBackendMode
import org.bakasu.bakasu.domain.model.MountBackendStatus
import org.bakasu.bakasu.domain.model.NomountInjectSummary
import org.bakasu.bakasu.domain.model.NomountStatus

class GetMountBackendStatusUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(): Result<MountBackendStatus> = repository.getMountBackendStatus()
}

class SetMountBackendModeUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(mode: MountBackendMode): Result<MountBackendStatus> = repository.setMountBackendMode(mode)
}

class GetNomountStatusUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(): Result<NomountStatus> = repository.getNomountStatus()
}

class InjectNomountRulesUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(): Result<NomountInjectSummary> = repository.injectRules()
}

class ClearNomountRulesUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(): Result<Unit> = repository.clearRules()
}

class HotLoadNomountModuleUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(moduleId: String): Result<Int> = repository.hotLoadModule(moduleId)
}

class HotUnloadNomountModuleUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(moduleId: String): Result<Int> = repository.hotUnloadModule(moduleId)
}

class SetNomountExcludedUidsUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(uids: Collection<Int>): Result<Unit> = repository.setExcludedUids(uids)
}

class SetNomountIsolatedBlockedUseCase(
    private val repository: NomountRepository,
) {
    suspend operator fun invoke(blocked: Boolean): Result<Unit> = repository.setIsolatedBlocked(blocked)
}
