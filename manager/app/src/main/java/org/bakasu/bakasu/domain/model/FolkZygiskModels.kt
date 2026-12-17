package org.bakasu.bakasu.domain.model

data class FolkZygiskEngineStatus(
    val installedVersion: String? = null,
    val matchesEmbeddedAssets: Boolean? = null,
    val canInstall: Boolean = false,
)

data class FolkZygiskAbiStatus(
    val abi: String,
    val supported: Boolean = false,
    val daemonRunning: Boolean = false,
    val daemonPid: Int = 0,
    val zygotePid: Int = 0,
    val injected: Boolean = false,
    val reason: String = "",
)

data class FolkZygiskRuntimeStatus(
    val schemaVersion: Int = 1,
    val bootId: String = "",
    val monitorPid: Int = 0,
    val ready: Boolean = false,
    val tracingState: Int = 0,
    val reason: String = "",
    val abis: List<FolkZygiskAbiStatus> = emptyList(),
)

data class FolkZygiskModule(
    val id: String,
    val name: String,
    val abis: List<String> = emptyList(),
)

data class FolkZygiskStatus(
    val schemaVersion: Int = 1,
    val enabled: Boolean = false,
    val engineAvailable: Boolean = false,
    val enableBlockers: List<String> = emptyList(),
    val externalProviders: List<String> = emptyList(),
    val injectionState: String = "inactive",
    val rebootRequired: Boolean? = null,
    val runtime: FolkZygiskRuntimeStatus? = null,
    val engine: FolkZygiskEngineStatus = FolkZygiskEngineStatus(),
    val modules: List<FolkZygiskModule> = emptyList(),
    val startupFailures: Int = 0,
    val startupBlocked: Boolean = false,
    val startupFailureCode: String? = null,
    val startupFailureDetail: String? = null,
    val startupGeneration: Long = 0L,
) {
    val canEnable: Boolean
        get() = enableBlockers.isEmpty()

    val isActive: Boolean
        get() = injectionState.equals("active", ignoreCase = true)
}
