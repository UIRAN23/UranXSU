package org.bakasu.bakasu.data.kernel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.shell.KsuCliRepository
import org.bakasu.bakasu.domain.model.FolkZygiskAbiStatus
import org.bakasu.bakasu.domain.model.FolkZygiskEngineStatus
import org.bakasu.bakasu.domain.model.FolkZygiskModule
import org.bakasu.bakasu.domain.model.FolkZygiskRuntimeStatus
import org.bakasu.bakasu.domain.model.FolkZygiskStatus
import org.json.JSONArray
import org.json.JSONObject

class FolkZygiskRepository(
    private val ksuCliRepository: KsuCliRepository,
) {
    private val operationMutex = Mutex()

    suspend fun getStatus(): Result<FolkZygiskStatus> = withContext(Dispatchers.IO) {
        runCatching {
            parseStatus(runKsudCommand("zygisk status --json"))
        }
    }

    suspend fun setEnabled(enabled: Boolean): Result<FolkZygiskStatus> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand(if (enabled) "zygisk enable" else "zygisk disable")
                parseStatus(runKsudCommand("zygisk status --json"))
            }
        }
    }

    suspend fun resetFailures(): Result<FolkZygiskStatus> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand("zygisk reset-failures")
                parseStatus(runKsudCommand("zygisk status --json"))
            }
        }
    }

    suspend fun recover(): Result<FolkZygiskStatus> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand("zygisk recover")
                parseStatus(runKsudCommand("zygisk status --json"))
            }
        }
    }

    suspend fun installEngine(): Result<FolkZygiskStatus> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching {
                runKsudCommand("zygisk install-engine")
                parseStatus(runKsudCommand("zygisk status --json"))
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

    private fun parseStatus(raw: String): FolkZygiskStatus {
        val json = JSONObject(extractJsonObject(raw))
        val engineJson = json.optJSONObject("engine")
        val engine = FolkZygiskEngineStatus(
            installedVersion = engineJson?.optStringOrNull("installed_version"),
            matchesEmbeddedAssets = engineJson?.optBooleanOrNull("matches_embedded_assets"),
            canInstall = engineJson?.optBoolean("can_install", false) ?: false,
        )
        val runtimeJson = json.optJSONObject("runtime")
        val runtime = runtimeJson?.let { rt ->
            val abisObj = rt.optJSONObject("abis")
            val abis = buildList {
                if (abisObj != null) {
                    val keys = abisObj.keys()
                    while (keys.hasNext()) {
                        val abiName = keys.next()
                        val item = abisObj.optJSONObject(abiName) ?: continue
                        add(
                            FolkZygiskAbiStatus(
                                abi = abiName,
                                supported = item.optBoolean("supported", false),
                                daemonRunning = item.optBoolean("daemon_running", false),
                                daemonPid = item.optInt("daemon_pid", 0),
                                zygotePid = item.optInt("zygote_pid", 0),
                                injected = item.optBoolean("injected", false),
                                reason = item.optString("reason", ""),
                            ),
                        )
                    }
                }
            }.sortedBy { it.abi }
            FolkZygiskRuntimeStatus(
                schemaVersion = rt.optInt("schema_version", 1),
                bootId = rt.optString("boot_id", ""),
                monitorPid = rt.optInt("monitor_pid", 0),
                ready = rt.optBoolean("ready", false),
                tracingState = rt.optInt("tracing_state", 0),
                reason = rt.optString("reason", ""),
                abis = abis,
            )
        }
        val modulesArr = json.optJSONArray("modules")
        val modules = buildList {
            if (modulesArr != null) {
                for (i in 0 until modulesArr.length()) {
                    val obj = modulesArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isNotEmpty()) {
                        add(
                            FolkZygiskModule(
                                id = id,
                                name = obj.optString("name", id).ifBlank { id },
                                abis = obj.optJSONArray("abis").toStringList(),
                            ),
                        )
                    }
                }
            }
        }
        return FolkZygiskStatus(
            schemaVersion = json.optInt("schema_version", 1),
            enabled = json.optBoolean("enabled", false),
            engineAvailable = json.optBoolean("engine_available", false),
            enableBlockers = json.optJSONArray("enable_blockers").toStringList(),
            externalProviders = json.optJSONArray("external_providers").toStringList(),
            injectionState = json.optString("injection_state", "inactive"),
            rebootRequired = json.optBooleanOrNull("reboot_required"),
            runtime = runtime,
            engine = engine,
            modules = modules,
            startupFailures = json.optInt("startup_failures", 0),
            startupBlocked = json.optBoolean("startup_blocked", false),
            startupFailureCode = json.optStringOrNull("startup_failure_code"),
            startupFailureDetail = json.optStringOrNull("startup_failure_detail"),
            startupGeneration = json.optLong("startup_generation", 0L),
        )
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "No JSON object in ksud output: $raw" }
        return raw.substring(start, end + 1)
    }
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            optString(i, "").trim().takeIf(String::isNotEmpty)?.let(::add)
        }
    }
}

private fun JSONObject.optStringOrNull(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, "").takeIf(String::isNotBlank)
}

private fun JSONObject.optBooleanOrNull(key: String): Boolean? {
    if (!has(key) || isNull(key)) return null
    return runCatching { getBoolean(key) }.getOrNull()
}
