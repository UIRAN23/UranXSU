package org.uranxsu.manager.data.susfs

import android.app.Application
import androidx.core.net.toUri
import org.uranxsu.manager.data.packageinfo.InstalledPackageRepository
import org.uranxsu.manager.domain.model.OpenRedirectItem as DomainOpenRedirectItem
import org.uranxsu.manager.domain.model.SuSFSConfig as DomainSuSFSConfig
import org.uranxsu.manager.domain.model.SuSFSLkmConfig as DomainSuSFSLkmConfig
import org.uranxsu.manager.domain.model.SuSFSLkmStatus as DomainSuSFSLkmStatus
import org.uranxsu.manager.domain.model.SuSFSSlotInfo as DomainSuSFSSlotInfo
import org.uranxsu.manager.domain.model.SuSFSStatus
import org.uranxsu.manager.domain.model.SuSFSStatusInfo as DomainSuSFSStatusInfo
import org.uranxsu.manager.domain.model.SuSFSUidFilterApp
import org.uranxsu.manager.domain.model.SusKstatItem as DomainSusKstatItem
import org.uranxsu.manager.domain.model.SusKstatStatically as DomainSusKstatStatically
import org.uranxsu.manager.domain.model.SusKstatType as DomainSusKstatType
import org.uranxsu.manager.domain.model.SusPathItem as DomainSusPathItem
import org.uranxsu.manager.domain.model.UidScheme as DomainUidScheme
import org.uranxsu.manager.domain.model.UnameConfig as DomainUnameConfig

class SuSFSRepository(
    private val application: Application,
    private val helper: SuSFSConfigHelper,
    private val installedPackages: InstalledPackageRepository,
) {
    suspend fun getStatus(): SuSFSStatus {
        val info = runCatching { helper.loadStatusInfo(forceRefresh = true) }
            .getOrElse { return SuSFSStatus(enabled = false, version = "", enabledFeatures = "") }
        val isEnabled = info.version.isNotEmpty() &&
            !info.version.equals("Unsupported", ignoreCase = true) &&
            !info.version.equals("unavailable", ignoreCase = true)
        return SuSFSStatus(
            enabled = isEnabled,
            version = info.version,
            enabledFeatures = if (isEnabled) info.enabledFeatures else "",
        )
    }

    suspend fun loadConfig(): DomainSuSFSConfig = helper.loadConfig().toDomain()
    suspend fun refreshConfig(): DomainSuSFSConfig = helper.refreshConfig().toDomain()
    suspend fun restoreDefaultConfig() = helper.restoreDefaultConfig()
    suspend fun setConfigEnabled(enabled: Boolean) = helper.setConfigEnabled(enabled)
    suspend fun loadStatusInfo(forceRefresh: Boolean = false): DomainSuSFSStatusInfo = helper.loadStatusInfo(forceRefresh).toDomain()

    suspend fun loadLkmStatus(forceRefresh: Boolean = false): DomainSuSFSLkmStatus = helper.loadLkmStatus(forceRefresh).toDomain()

    suspend fun loadLkmNow(kmi: String? = null, applyConfig: Boolean = true): Boolean = helper.loadLkmNow(kmi, applyConfig)

    suspend fun setLkmConfig(config: DomainSuSFSLkmConfig): Boolean = helper.setLkmConfig(config.toData())

    suspend fun loadLkmLog(): String = helper.loadLkmLog()

    suspend fun addSusPath(path: String) = helper.addSusPath(path)
    suspend fun addSusPathLoop(path: String) = helper.addSusPathLoop(path)
    suspend fun removeSusPath(path: String) = helper.removeSusPath(path)
    suspend fun addSusKstat(path: String) = helper.addSusKstat(path)
    suspend fun addSusKstatFullClone(path: String) = helper.addSusKstatFullClone(path)
    suspend fun addSusKstatStatically(path: String, values: DomainSusKstatStatically) = helper.addSusKstatStatically(
        path,
        values.ino,
        values.dev,
        values.nlink,
        values.size,
        values.atime,
        values.atime_nsec,
        values.mtime,
        values.mtime_nsec,
        values.ctime,
        values.ctime_nsec,
        values.blocks,
        values.blksize,
    )

    suspend fun removeSusKstat(path: String) = helper.removeSusKstat(path)
    suspend fun setUname(release: String, version: String) = helper.setUname(release, version)
    suspend fun loadSlotInfo(): List<DomainSuSFSSlotInfo>? = helper.loadSlotInfo()?.map { it.toDomain() }

    suspend fun enableLog(enabled: Boolean) = helper.enableLog(enabled)
    suspend fun hideSusMntsForNonSuProcs(enabled: Boolean) = helper.hideSusMntsForNonSuProcs(enabled)

    suspend fun enableAvcLogSpoofing(enabled: Boolean) = helper.enableAvcLogSpoofing(enabled)
    suspend fun setCmdlineOrBootconfig(path: String) = helper.setCmdlineOrBootconfig(path)
    suspend fun addOpenRedirect(
        targetPath: String,
        redirectedPath: String,
        uidScheme: DomainUidScheme,
    ) = helper.addOpenRedirect(targetPath, redirectedPath, uidScheme.toData())

    suspend fun removeOpenRedirect(targetPath: String) = helper.removeOpenRedirect(targetPath)
    suspend fun addSusMap(path: String) = helper.addSusMap(path)
    suspend fun removeSusMap(path: String) = helper.removeSusMap(path)
    suspend fun setPriorityUidFilter(packages: Set<String>) = helper.setPriorityUidFilter(packages)

    suspend fun setSusPathUidFilter(packages: Set<String>) = helper.setSusPathUidFilter(packages)

    suspend fun loadUidFilterApps(): List<SuSFSUidFilterApp> {
        installedPackages.refresh().getOrThrow()
        return installedPackages.packages.value
            .filter { (it.uid % 100000) in 10000..19999 }
            .distinctBy { it.packageName }
            .map {
                SuSFSUidFilterApp(
                    packageName = it.packageName,
                    label = it.appLabel.ifBlank { it.packageName },
                    isSystem = it.isSystem,
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    suspend fun exportConfig(uri: String) = helper.exportConfigToUri(application, uri.toUri())
    suspend fun importConfig(uri: String) = helper.importConfigFromUri(application, uri.toUri())

    private fun SuSFSConfig.toDomain(): DomainSuSFSConfig = DomainSuSFSConfig(
        version = version,
        enabled = enabled,
        cmdline_or_bootconfig = cmdline_or_bootconfig,
        avc_log_spoofing = avc_log_spoofing,
        logging = logging,
        hide_sus_mnts_for_non_su_procs = hide_sus_mnts_for_non_su_procs,
        uname = DomainUnameConfig(uname.version, uname.release),
        sus_path = sus_path.mapTo(linkedSetOf()) {
            DomainSusPathItem(it.path, it.is_loop)
        },
        sus_kstat = sus_kstat.mapTo(linkedSetOf()) {
            DomainSusKstatItem(
                path = it.path,
                spoof_type = it.spoof_type.toDomain(),
                statically = it.statically?.toDomain(),
            )
        },
        open_redirect = open_redirect.mapTo(linkedSetOf()) {
            DomainOpenRedirectItem(it.target_path, it.redirected_path, it.uid_scheme.toDomain())
        },
        sus_map = sus_map,
        priority_uid_filter = priority_uid_filter.orEmpty(),
        sus_path_uid_filter = sus_path_uid_filter.orEmpty(),
    )

    private fun SuSFSStatusInfo.toDomain(): DomainSuSFSStatusInfo = DomainSuSFSStatusInfo(version, enabledFeatures, variant)

    private fun SuSFSLkmConfigData.toDomain(): DomainSuSFSLkmConfig = DomainSuSFSLkmConfig(
        autoLoad = autoLoad,
        earlyLoad = earlyLoad,
        kmiOverride = kmiOverride,
        exposeProc = exposeProc,
        suCtx = suCtx,
        avcSuCtx = avcSuCtx,
    )

    private fun DomainSuSFSLkmConfig.toData(): SuSFSLkmConfigData = SuSFSLkmConfigData(
        autoLoad = autoLoad,
        earlyLoad = earlyLoad,
        kmiOverride = kmiOverride,
        exposeProc = exposeProc,
        suCtx = suCtx,
        avcSuCtx = avcSuCtx,
    )

    private fun SuSFSLkmStatusData.toDomain(): DomainSuSFSLkmStatus = DomainSuSFSLkmStatus(
        source = source,
        version = version,
        variant = variant,
        activeKmi = activeKmi,
        detectedKmi = detectedKmi,
        availableKmis = availableKmis,
        lkmLoaded = lkmLoaded,
        config = config.toDomain(),
        lastError = lastError,
    )

    private fun SuSFSSlotInfo.toDomain(): DomainSuSFSSlotInfo = DomainSuSFSSlotInfo(slotName, uname, buildTime)

    private fun SusKstatType.toDomain(): DomainSusKstatType = when (this) {
        SusKstatType.Normal -> DomainSusKstatType.Normal
        SusKstatType.FullClone -> DomainSusKstatType.FullClone
        SusKstatType.Statically -> DomainSusKstatType.Statically
    }

    private fun SusKstatStatically.toDomain(): DomainSusKstatStatically = DomainSusKstatStatically(
        ino, dev, nlink, size, atime, atime_nsec, mtime, mtime_nsec,
        ctime, ctime_nsec, blocks, blksize,
    )

    private fun DomainUidScheme.toData(): UidScheme = UidScheme.entries.first { it.value == value }

    private fun UidScheme.toDomain(): DomainUidScheme = DomainUidScheme.entries.first { it.value == value }
}
