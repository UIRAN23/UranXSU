package org.bakasu.bakasu.domain.usecase

import org.bakasu.bakasu.data.kernel.FolkZygiskRepository
import org.bakasu.bakasu.domain.model.FolkZygiskStatus

class GetFolkZygiskStatusUseCase(
    private val repository: FolkZygiskRepository,
) {
    suspend operator fun invoke(): Result<FolkZygiskStatus> = repository.getStatus()
}

class SetFolkZygiskEnabledUseCase(
    private val repository: FolkZygiskRepository,
) {
    suspend operator fun invoke(enabled: Boolean): Result<FolkZygiskStatus> = repository.setEnabled(enabled)
}

class ResetFolkZygiskFailuresUseCase(
    private val repository: FolkZygiskRepository,
) {
    suspend operator fun invoke(): Result<FolkZygiskStatus> = repository.resetFailures()
}

class RecoverFolkZygiskUseCase(
    private val repository: FolkZygiskRepository,
) {
    suspend operator fun invoke(): Result<FolkZygiskStatus> = repository.recover()
}

class InstallFolkZygiskEngineUseCase(
    private val repository: FolkZygiskRepository,
) {
    suspend operator fun invoke(): Result<FolkZygiskStatus> = repository.installEngine()
}
