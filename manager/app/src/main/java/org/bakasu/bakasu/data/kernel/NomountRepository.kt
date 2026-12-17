package org.bakasu.bakasu.data.kernel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.MountBackendMode
import org.bakasu.bakasu.domain.model.MountBackendStatus
import org.bakasu.bakasu.domain.model.NomountDriverState
import org.bakasu.bakasu.domain.model.NomountInjectSummary
import org.bakasu.bakasu.domain.model.NomountModuleEntry
import org.bakasu.bakasu.domain.model.NomountStatus
import org.json.JSONObject

class NomountRepository(
    private val ksuCliRepository: KsuCliRepository,
) {
    private val operationMutex = Mutex()

    suspend fun getMountBackendStatus(): Result<MountBackendStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val stdout = runKsudCommand("mount status --json")
            parseMountBackendStatus(stdout)
        }
    }

    suspend fun setMountBackendMode(mode: MountBackendMode): Result<MountBackendStatus> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand("mount set-mode ${mode.cliValue}")
                parseMountBackendStatus(runKsudCommand("mount status --json"))
            }
        }
    }

    suspend fun getNomountStatus(): Result<NomountStatus> = withContext(Dispatchers.IO) {
        runCatching {
            val stdout = runKsudCommand("nomount status --json")
            parseNomountStatus(stdout)
        }
    }

    suspend fun injectRules(): Result<NomountInjectSummary> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val stdout = runKsudCommand("nomount inject --json")
                val json = JSONObject(extractJsonObject(stdout))
                val warningsArr = json.optJSONArray("warnings")
                val warnings = buildList {
                    if (warningsArr != null) {
                        for (i in 0 until warningsArr.length()) {
                            warningsArr.optString(i).takeIf(String::isNotBlank)?.let(::add)
                        }
                    }
                }
                NomountInjectSummary(
                    driverState = json.optString("driver_state", ""),
                    driverVersion = json.optNullableString("driver_version"),
                    rulesApplied = json.optInt("rules_applied", 0),
                    rulesSkipped = json.optInt("rules_skipped", 0),
                    warnings = warnings,
                )
            }
        }
    }

    suspend fun clearRules(): Result<Unit> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand("nomount clear")
                Unit
            }
        }
    }

    suspend fun hotLoadModule(moduleId: String): Result<Int> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val safeId = validateModuleId(moduleId)
                val stdout = runKsudCommand("nomount hot-load '$safeId'")
                parseKeyInt(stdout, "rules_applied")
            }
        }
    }

    suspend fun hotUnloadModule(moduleId: String): Result<Int> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val safeId = validateModuleId(moduleId)
                val stdout = runKsudCommand("nomount hot-unload '$safeId'")
                parseKeyInt(stdout, "rules_removed")
            }
        }
    }

    suspend fun setExcludedUids(uids: Collection<Int>): Result<Unit> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val sanitized = uids.filter { it >= 0 }.distinct().sorted()
                val args = if (sanitized.isEmpty()) {
                    "nomount uid set"
                } else {
                    "nomount uid set ${sanitized.joinToString(" ")}"
                }
                runKsudCommand(args)
                Unit
            }
        }
    }

    suspend fun setIsolatedBlocked(blocked: Boolean): Result<Unit> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                val stateArg = if (blocked) "on" else "off"
                runKsudCommand("nomount uid isolated $stateArg")
                Unit
            }
        }
    }

    private fun runKsudCommand(args: String): String {
        val shell = ksuCliRepository.getRootShell()
        val out = ArrayList<String>()
        val err = ArrayList<String>()
        val cmd = "${ksuCliRepository.getKsuDaemonPath()} $args"
        val result = shell.newJob().add(cmd).to(out, err).exec()
        val stdout = out.joinToString("\n").trim()
        if (!result.isSuccess) {
            val stderr = err.joinToString("\n").trim()
            val detail = stderr.ifBlank { stdout }.ifBlank { "ksud $args failed (code ${result.code})" }
            error(detail)
        }
        return stdout
    }

    private fun parseMountBackendStatus(raw: String): MountBackendStatus {
        val json = JSONObject(extractJsonObject(raw))
        return MountBackendStatus(
            schemaVersion = json.optInt("schema_version", 2),
            configuredMode = MountBackendMode.fromCliValue(json.optNullableString("configured_mode"))
                ?: MountBackendMode.NOMOUNT,
            nextProvider = json.optString("next_provider", ""),
            metamoduleId = json.optNullableString("metamodule_id"),
            metamoduleEnabled = json.optBoolean("metamodule_enabled", false),
            nomountMetaEmulated = json.optBoolean("nomount_meta_emulated", false),
            nomountAssetsAvailable = json.optBoolean("nomount_assets_available", false),
            bootId = json.optNullableString("boot_id"),
            bootProvider = json.optNullableString("boot_provider"),
            bootResult = json.optString("boot_result", "unknown"),
            targetCount = json.optNullableInt("target_count"),
            bootWarning = json.optNullableString("boot_warning"),
            bootWarningCode = json.optNullableString("boot_warning_code"),
            error = json.optNullableString("error"),
        )
    }

    private fun parseNomountStatus(raw: String): NomountStatus {
        val json = JSONObject(extractJsonObject(raw))
        val modulesArr = json.optJSONArray("modules")
        val modules = buildList {
            if (modulesArr != null) {
                for (i in 0 until modulesArr.length()) {
                    val obj = modulesArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isNotEmpty()) {
                        add(NomountModuleEntry(id = id, rules = obj.optInt("rules", 0)))
                    }
                }
            }
        }
        val uids = parseIntArray(json.optJSONArray("uids"))
        val uidsActive = json.optJSONArray("uids_active")?.let(::parseIntArray)
        return NomountStatus(
            schemaVersion = json.optInt("schema_version", 2),
            driverState = NomountDriverState.fromRaw(json.optNullableString("driver_state")),
            driverVersion = json.optNullableString("driver_version"),
            apiOk = json.optBoolean("api_ok", false),
            rulesExpected = json.optInt("rules_expected", 0),
            rulesApplied = json.optInt("rules_applied", 0),
            kernelRules = json.optNullableInt("kernel_rules"),
            modules = modules,
            uids = uids,
            uidsActive = uidsActive,
            deferredTo = json.optNullableString("deferred_to"),
            ownsInjection = json.optBoolean("owns_injection", true),
            dataVerified = json.optBoolean("data_verified", false),
            dataError = json.optNullableString("data_error"),
            driverKind = json.optNullableString("driver_kind"),
            lastAction = json.optNullableString("last_action"),
            unavailableCode = json.optNullableString("unavailable_code"),
            unavailableDetail = json.optNullableString("unavailable_detail"),
            uidCount = json.optInt("uid_count", uids.size),
            isolatedBlocked = json.optBoolean("isolated_blocked", false),
            error = json.optNullableString("error"),
        )
    }

    private fun parseIntArray(array: org.json.JSONArray?): List<Int> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val value = array.optInt(i, -1)
                if (value >= 0) add(value)
            }
        }
    }

    private fun parseKeyInt(stdout: String, key: String): Int {
        val prefix = "$key="
        return stdout.lineSequence()
            .map(String::trim)
            .firstOrNull { it.startsWith(prefix) }
            ?.removePrefix(prefix)
            ?.toIntOrNull()
            ?: 0
    }

    private fun validateModuleId(moduleId: String): String {
        val trimmed = moduleId.trim()
        require(trimmed.matches(MODULE_ID_REGEX)) { "Invalid module ID: $moduleId" }
        return trimmed
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "No JSON object in ksud output: $raw" }
        return raw.substring(start, end + 1)
    }

    private companion object {
        val MODULE_ID_REGEX = Regex("^[a-zA-Z0-9._-]+$")
    }
}

private fun JSONObject.optNullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, "").takeIf(String::isNotBlank)
}

private fun JSONObject.optNullableInt(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    return runCatching { getInt(key) }.getOrNull()
}
