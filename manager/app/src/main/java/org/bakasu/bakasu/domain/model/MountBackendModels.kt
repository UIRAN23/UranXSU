package org.bakasu.bakasu.domain.model

const val NOMOUNT_VIRTUAL_META_ID = "uranxsu_nomount"

enum class MountBackendMode(val cliValue: String) {
    NOMOUNT("nomount"),
    METAMODULE("metamodule"),
    ;

    companion object {
        fun fromCliValue(value: String?): MountBackendMode? = when (value?.trim()?.lowercase()) {
            "nomount", "builtin_nomount" -> NOMOUNT
            "metamodule", "none", "auto", "off" -> METAMODULE
            else -> null
        }
    }
}

data class MountBackendStatus(
    val schemaVersion: Int = 2,
    val configuredMode: MountBackendMode = MountBackendMode.NOMOUNT,
    val nextProvider: String = "",
    val metamoduleId: String? = null,
    val metamoduleEnabled: Boolean = false,
    val nomountMetaEmulated: Boolean = false,
    val nomountAssetsAvailable: Boolean = false,
    val bootId: String? = null,
    val bootProvider: String? = null,
    val bootResult: String = "unknown",
    val targetCount: Int? = null,
    val bootWarning: String? = null,
    val bootWarningCode: String? = null,
    val error: String? = null,
)

enum class NomountDriverState(val raw: String) {
    READY("ready"),
    OUTDATED("outdated"),
    ABSENT("absent"),
    UNKNOWN("unknown"),
    ;

    companion object {
        fun fromRaw(raw: String?): NomountDriverState = entries.firstOrNull {
            it.raw.equals(raw, ignoreCase = true)
        } ?: UNKNOWN
    }
}

data class NomountModuleEntry(
    val id: String,
    val rules: Int,
)

data class NomountStatus(
    val schemaVersion: Int = 2,
    val driverState: NomountDriverState = NomountDriverState.UNKNOWN,
    val driverVersion: String? = null,
    val apiOk: Boolean = false,
    val rulesExpected: Int = 0,
    val rulesApplied: Int = 0,
    val kernelRules: Int? = null,
    val modules: List<NomountModuleEntry> = emptyList(),
    val uids: List<Int> = emptyList(),
    val uidsActive: List<Int>? = null,
    val deferredTo: String? = null,
    val ownsInjection: Boolean = true,
    val dataVerified: Boolean = false,
    val dataError: String? = null,
    val driverKind: String? = null,
    val lastAction: String? = null,
    val unavailableCode: String? = null,
    val unavailableDetail: String? = null,
    val uidCount: Int = 0,
    val isolatedBlocked: Boolean = false,
    val error: String? = null,
)

data class NomountInjectSummary(
    val driverState: String = "",
    val driverVersion: String? = null,
    val rulesApplied: Int = 0,
    val rulesSkipped: Int = 0,
    val warnings: List<String> = emptyList(),
)
