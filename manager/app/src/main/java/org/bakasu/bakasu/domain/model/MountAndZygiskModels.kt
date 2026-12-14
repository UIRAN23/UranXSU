package org.bakasu.bakasu.domain.model

import android.content.pm.PackageInfo
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import org.bakasu.bakasu.R
import org.json.JSONObject

/**
 * User-selected module mount backend matching `ksud mount set-mode`.
 */
enum class MountMode(val token: String) {
    NOMOUNT("nomount"),
    METAMODULE("metamodule"),
    ;

    companion object {
        fun fromToken(token: String?): MountMode? = entries.firstOrNull { it.token == token }
    }
}

enum class MountProvider(val token: String) {
    NOMOUNT("nomount"),
    METAMODULE("metamodule"),
    NONE("none"),
    ;

    companion object {
        fun fromToken(token: String?): MountProvider? = entries.firstOrNull { it.token == token }
    }
}

@Immutable
data class MountModeStatus(
    val configuredMode: MountMode,
    val nextProvider: MountProvider?,
    val metamoduleId: String?,
    val metamoduleEnabled: Boolean,
    val nomountMetaEmulated: Boolean,
    val nomountAssetsAvailable: Boolean,
    val bootProvider: MountProvider?,
    val bootResult: String,
    val targetCount: Int?,
    val bootWarning: String?,
    val error: String?,
) {
    companion object {
        fun fromJson(json: JSONObject): MountModeStatus {
            val mode = MountMode.fromToken(json.optStringOrNull("configured_mode"))
                ?: error("mount status missing configured_mode")
            return MountModeStatus(
                configuredMode = mode,
                nextProvider = MountProvider.fromToken(json.optStringOrNull("next_provider")),
                metamoduleId = json.optStringOrNull("metamodule_id"),
                metamoduleEnabled = json.optBoolean("metamodule_enabled", false),
                nomountMetaEmulated = json.optBoolean("nomount_meta_emulated", false),
                nomountAssetsAvailable = json.optBoolean("nomount_assets_available", false),
                bootProvider = MountProvider.fromToken(json.optStringOrNull("boot_provider")),
                bootResult = json.optString("boot_result", "unknown"),
                targetCount = if (json.has("target_count") && !json.isNull("target_count")) {
                    json.optInt("target_count", 0)
                } else {
                    null
                },
                bootWarning = json.optStringOrNull("boot_warning"),
                error = json.optStringOrNull("error"),
            )
        }
    }
}

enum class NomountDriverState(val token: String) {
    ABSENT("absent"),
    OUTDATED("outdated"),
    READY("ready"),
    ;

    companion object {
        fun fromToken(token: String?): NomountDriverState? = entries.firstOrNull { it.token == token }
    }
}

@Immutable
data class NomountModule(
    val id: String,
    val rules: Int,
)

@Immutable
data class NomountStatus(
    val driverState: NomountDriverState,
    val driverVersion: String?,
    val apiOk: Boolean,
    val rulesExpected: Int,
    val rulesApplied: Int,
    val kernelRules: Int,
    val modules: List<NomountModule>,
    val uids: List<Int>,
    val uidsActive: List<Int>,
    val deferredTo: String?,
    val ownsInjection: Boolean,
    val dataVerified: String?,
    val dataError: String?,
    val driverKind: String?,
    val unavailableCode: String?,
    val unavailableDetail: String?,
    val uidCount: Int,
    val isolatedBlocked: Boolean,
    val error: String?,
) {
    val injected: Boolean
        get() = apiOk &&
            rulesApplied >= rulesExpected &&
            rulesExpected > 0 &&
            dataVerified != null &&
            dataError == null

    companion object {
        fun fromJson(json: JSONObject): NomountStatus {
            val state = NomountDriverState.fromToken(json.optStringOrNull("driver_state"))
                ?: error("nomount status missing driver_state")
            val modules = json.optJSONArray("modules")?.let { array ->
                List(array.length()) { index ->
                    val entry = array.optJSONObject(index) ?: error("invalid module entry")
                    NomountModule(
                        id = entry.optStringOrNull("id") ?: error("module entry without id"),
                        rules = entry.optInt("rules", 0),
                    )
                }
            }.orEmpty()
            return NomountStatus(
                driverState = state,
                driverVersion = json.optStringOrNull("driver_version"),
                apiOk = json.optBoolean("api_ok", false),
                rulesExpected = json.optInt("rules_expected", 0),
                rulesApplied = json.optInt("rules_applied", 0),
                kernelRules = json.optInt("kernel_rules", json.optInt("rules_applied", 0)),
                modules = modules,
                uids = json.optIntList("uids"),
                uidsActive = json.optIntList("uids_active"),
                deferredTo = json.optStringOrNull("deferred_to"),
                ownsInjection = json.optBoolean("owns_injection", false),
                dataVerified = json.optStringOrNull("data_verified"),
                dataError = json.optStringOrNull("data_error"),
                driverKind = json.optStringOrNull("driver_kind"),
                unavailableCode = json.optStringOrNull("unavailable_code"),
                unavailableDetail = json.optStringOrNull("unavailable_detail"),
                uidCount = json.optInt("uid_count", 0),
                isolatedBlocked = json.optBoolean("isolated_blocked", false),
                error = json.optStringOrNull("error"),
            )
        }
    }
}

@Immutable
data class NomountExclusionApp(
    val uid: Int,
    val label: String,
    val packageName: String,
    val isSystem: Boolean,
    val packageInfo: PackageInfo?,
    val appCount: Int = 1,
)

@Immutable
data class FolkZygiskModule(
    val id: String,
    val name: String,
    val abis: List<String>,
)

@Immutable
data class FolkZygiskAbiStatus(
    val supported: Boolean,
    val injected: Boolean,
    val daemonRunning: Boolean,
    val daemonPid: Int,
    val zygotePid: Int,
    val reason: String,
)

@Immutable
data class FolkZygiskStatus(
    val enabled: Boolean,
    val engineAvailable: Boolean,
    val enableBlockers: List<String>,
    val externalProviders: List<String>,
    val injectionState: String,
    val rebootRequired: Boolean?,
    val startupFailures: Long,
    val startupBlocked: Boolean,
    val startupFailureCode: String?,
    val startupFailureDetail: String?,
    val startupGeneration: Long,
    val runtimeAbis: Map<String, FolkZygiskAbiStatus> = emptyMap(),
    val engineVersion: String? = null,
    val matchesAssets: Boolean? = null,
    val canInstall: Boolean = false,
    val pendingRestart: Boolean = false,
    val modules: List<FolkZygiskModule> = emptyList(),
) {
    fun providesImplementation(): Boolean =
        (enabled && (engineAvailable || injectionState in INJECTING_STATES)) || externalProviders.isNotEmpty()

    companion object {
        private val INJECTING_STATES = setOf("injected", "partial", "starting")

        fun fromJson(json: JSONObject): FolkZygiskStatus {
            check(json.optInt("schema_version", -1) == 1) { "Unsupported FolkZygisk schema" }
            val state = json.optStringOrNull("injection_state")
                ?: error("Invalid FolkZygisk injection_state")
            fun stringList(key: String): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
            }
            val runtimeAbis = if (json.isNull("runtime")) {
                emptyMap()
            } else {
                val abis = json.optJSONObject("runtime")?.optJSONObject("abis")
                listOf("64", "32").mapNotNull { bits ->
                    val abi = abis?.optJSONObject(bits) ?: return@mapNotNull null
                    bits to FolkZygiskAbiStatus(
                        supported = abi.optBoolean("supported", false),
                        injected = abi.optBoolean("injected", false),
                        daemonRunning = abi.optBoolean("daemon_running", false),
                        daemonPid = abi.optInt("daemon_pid", -1),
                        zygotePid = abi.optInt("zygote_pid", -1),
                        reason = abi.optString("reason", ""),
                    )
                }.toMap()
            }
            val engine = if (json.isNull("engine")) null else json.optJSONObject("engine")
            return FolkZygiskStatus(
                enabled = json.optBoolean("enabled", false),
                engineAvailable = json.optBoolean("engine_available", false),
                enableBlockers = stringList("enable_blockers"),
                externalProviders = stringList("external_providers"),
                injectionState = state,
                rebootRequired = if (!json.has("reboot_required") || json.isNull("reboot_required")) {
                    null
                } else {
                    json.optBoolean("reboot_required", false)
                },
                startupFailures = json.optLong("startup_failures", 0L),
                startupBlocked = json.optBoolean("startup_blocked", false),
                startupFailureCode = json.optStringOrNull("startup_failure_code"),
                startupFailureDetail = json.optStringOrNull("startup_failure_detail"),
                startupGeneration = json.optLong("startup_generation", 0L),
                runtimeAbis = runtimeAbis,
                engineVersion = engine?.optStringOrNull("installed_version"),
                matchesAssets = if (engine != null && engine.has("matches_embedded_assets") && !engine.isNull("matches_embedded_assets")) {
                    engine.optBoolean("matches_embedded_assets", false)
                } else {
                    null
                },
                canInstall = engine?.optBoolean("can_install", false) == true,
                modules = json.optJSONArray("modules")?.let { array ->
                    List(array.length()) { idx ->
                        val obj = array.optJSONObject(idx) ?: return@List null
                        val id = obj.optString("id")
                        val abisArr = obj.optJSONArray("abis")
                        FolkZygiskModule(
                            id = id,
                            name = obj.optString("name").ifBlank { id },
                            abis = if (abisArr != null) List(abisArr.length()) { abisArr.optString(it) } else emptyList(),
                        )
                    }.filterNotNull()
                }.orEmpty(),
            )
        }
    }
}

enum class FolkZygiskAction(
    @param:StringRes val titleRes: Int,
    @param:StringRes val summaryRes: Int,
) {
    Enable(R.string.folkzygisk_next_enabled, R.string.folkzygisk_reboot_required),
    Disable(R.string.folkzygisk_next_disabled, R.string.folkzygisk_reboot_required),
    Recover(R.string.folkzygisk_recover, R.string.folkzygisk_recover_summary),
    Reset(R.string.folkzygisk_reset_failures, R.string.folkzygisk_reset_failures_summary),
    Install(R.string.folkzygisk_install_engine, R.string.folkzygisk_install_engine_summary),
}

private fun JSONObject.optStringOrNull(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key, "").takeIf { it.isNotEmpty() }

private fun JSONObject.optIntList(key: String): List<Int> {
    val array = optJSONArray(key) ?: return emptyList()
    return List(array.length()) { index -> array.optInt(index, 0) }
}
