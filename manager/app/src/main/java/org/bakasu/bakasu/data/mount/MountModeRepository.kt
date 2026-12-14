package org.bakasu.bakasu.data.mount

import com.topjohnwu.superuser.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.MountMode
import org.bakasu.bakasu.domain.model.MountModeStatus
import org.bakasu.bakasu.domain.model.NomountStatus
import org.json.JSONObject

class MountModeRepository(
    private val ksuCliRepository: KsuCliRepository,
) {
    private val mutableMountStatus = MutableStateFlow<MountModeStatus?>(null)
    val mountStatus: StateFlow<MountModeStatus?> = mutableMountStatus.asStateFlow()

    private val mutableNomountStatus = MutableStateFlow<NomountStatus?>(null)
    val nomountStatus: StateFlow<NomountStatus?> = mutableNomountStatus.asStateFlow()

    suspend fun getMountStatus(): Result<MountModeStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val result = ksuCliRepository.execKsudResult("mount status --json")
            check(result.isSuccess) { "ksud mount status failed (exit ${result.code})" }
            val payload = result.out.firstOrNull { it.isNotBlank() }
                ?: error("ksud mount status returned no payload")
            MountModeStatus.fromJson(JSONObject(payload)).also {
                mutableMountStatus.value = it
            }
        }
    }

    suspend fun setMountMode(mode: MountMode): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val res = ksuCliRepository.execKsudResult("mount set-mode ${mode.token}", newShell = true)
            check(res.isSuccess) {
                val msg = res.err.joinToString("\n").ifBlank { res.out.joinToString("\n") }
                msg.ifBlank { "ksud mount set-mode ${mode.token} failed" }
            }
            getMountStatus()
        }.map { }
    }

    suspend fun getNomountStatus(): Result<NomountStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val result = ksuCliRepository.execKsudResult("nomount status --json")
            check(result.isSuccess) { "ksud nomount status failed (exit ${result.code})" }
            val payload = result.out.firstOrNull { it.isNotBlank() }
                ?: error("ksud nomount status returned no payload")
            NomountStatus.fromJson(JSONObject(payload)).also {
                mutableNomountStatus.value = it
            }
        }
    }

    suspend fun listNomountRulesJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val result = ksuCliRepository.execKsudResult("nomount list --json")
            check(result.isSuccess) { "ksud nomount list failed (exit ${result.code})" }
            result.out.joinToString("\n")
        }
    }

    suspend fun setNomountIsolated(enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val state = if (enabled) "on" else "off"
            check(ksuCliRepository.execKsud("nomount uid isolated $state", true)) {
                "ksud nomount uid isolated $state failed"
            }
        }
    }

    suspend fun injectNomountRules(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(ksuCliRepository.execKsud("nomount inject", true)) {
                "ksud nomount inject failed"
            }
        }
    }

    suspend fun clearNomountRules(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(ksuCliRepository.execKsud("nomount clear", true)) {
                "ksud nomount clear failed"
            }
        }
    }

    suspend fun clearNomountEverything(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            check(ksuCliRepository.execKsud("nomount clear", true)) {
                "ksud nomount clear failed"
            }
            check(ksuCliRepository.execKsud("nomount uid set", true)) {
                "ksud nomount uid set failed"
            }
        }
    }

    suspend fun setNomountUids(uids: List<Int>): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val list = uids.distinct().sorted().joinToString(" ")
            val command = if (list.isEmpty()) "nomount uid set" else "nomount uid set $list"
            check(ksuCliRepository.execKsud(command, true)) {
                "ksud $command failed"
            }
        }
    }

    suspend fun hotLoadNomountModule(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            checkSafeModuleId(id)
            check(ksuCliRepository.execKsud("nomount hot-load ${shellQuote(id)}", true)) {
                "ksud nomount hot-load failed"
            }
        }
    }

    suspend fun hotUnloadNomountModule(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            checkSafeModuleId(id)
            check(ksuCliRepository.execKsud("nomount hot-unload ${shellQuote(id)}", true)) {
                "ksud nomount hot-unload failed"
            }
        }
    }

    suspend fun setModuleSkipMount(id: String, skip: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            checkSafeModuleId(id)
            val flagPath = shellQuote("/data/adb/modules/$id/skip_mount")
            val cmd = if (skip) "touch $flagPath" else "rm -f $flagPath"
            check(ShellUtils.fastCmdResult(ksuCliRepository.getRootShell(), cmd)) {
                "Failed to update skip_mount for $id"
            }
        }
    }

    private fun checkSafeModuleId(id: String) {
        require(id.isNotBlank() && '/' !in id && '\\' !in id && id != "." && id != "..") {
            "Unsafe module id: $id"
        }
    }

    private fun shellQuote(value: String): String = "'${value.replace("'", "'\"'\"'")}'"
}
