package org.bakasu.bakasu.data.zygisk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.FolkZygiskAction
import org.bakasu.bakasu.domain.model.FolkZygiskStatus
import org.json.JSONObject

class FolkZygiskRepository(
    private val ksuCliRepository: KsuCliRepository,
) {
    private val lock = Mutex()
    private val mutableStatus = MutableStateFlow<FolkZygiskStatus?>(null)
    val status: StateFlow<FolkZygiskStatus?> = mutableStatus.asStateFlow()
    private var pendingGeneration: Long? = null

    suspend fun getStatus(): Result<FolkZygiskStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val result = ksuCliRepository.execKsudResult("zygisk status --json")
            check(result.isSuccess) { "ksud zygisk status failed (exit ${result.code})" }
            val payload = result.out.firstOrNull { it.isNotBlank() }
                ?: error("ksud zygisk status returned empty payload")
            val parsed = FolkZygiskStatus.fromJson(JSONObject(payload)).let { fresh ->
                if (pendingGeneration != null && pendingGeneration == fresh.startupGeneration) {
                    fresh.copy(pendingRestart = true)
                } else {
                    fresh
                }
            }
            mutableStatus.value = parsed
            parsed
        }
    }

    suspend fun performAction(action: FolkZygiskAction): Result<FolkZygiskStatus> = withContext(Dispatchers.IO) {
        if (!lock.tryLock()) {
            return@withContext Result.failure(IllegalStateException("Zygisk operation already in progress"))
        }
        try {
            runCatching {
                val command = when (action) {
                    FolkZygiskAction.Enable -> "zygisk enable"
                    FolkZygiskAction.Disable -> "zygisk disable"
                    FolkZygiskAction.Install -> "zygisk install-engine"
                    FolkZygiskAction.Recover -> "zygisk recover"
                    FolkZygiskAction.Reset -> "zygisk reset-failures"
                }
                val oldGen = mutableStatus.value?.startupGeneration
                val execRes = ksuCliRepository.execKsudResult(command, newShell = true)
                check(execRes.isSuccess) {
                    execRes.err.joinToString("\n").ifBlank { "ksud $command failed (exit ${execRes.code})" }
                }
                if (action in setOf(FolkZygiskAction.Enable, FolkZygiskAction.Disable, FolkZygiskAction.Recover)) {
                    pendingGeneration = oldGen
                }
                getStatus().getOrThrow()
            }
        } finally {
            lock.unlock()
        }
    }
}
