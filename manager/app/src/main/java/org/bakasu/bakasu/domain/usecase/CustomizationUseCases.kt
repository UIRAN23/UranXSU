package org.bakasu.bakasu.domain.usecase

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow
import org.bakasu.bakasu.data.theme.HomeCustomizationRepository
import org.bakasu.bakasu.data.theme.ThemeBundleExportMetadata
import org.bakasu.bakasu.data.theme.ThemeBundleRepository
import org.bakasu.bakasu.domain.model.HomeBannerConfig
import org.bakasu.bakasu.domain.model.HomeCardId
import org.bakasu.bakasu.domain.model.HomeCustomizationState
import org.bakasu.bakasu.domain.model.HomeHeaderConfig
import org.bakasu.bakasu.domain.model.HomeInfoRowId
import org.bakasu.bakasu.domain.model.HomeLayoutConfig
import org.bakasu.bakasu.domain.model.PreparedThemeBundle
import org.bakasu.bakasu.domain.model.ThemeBundlePart

class ObserveHomeCustomizationUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(): StateFlow<HomeCustomizationState> = repository.state
}

class UpdateHomeHeaderConfigUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(transform: (HomeHeaderConfig) -> HomeHeaderConfig) {
        repository.updateHeader(transform)
    }
}

class UpdateHomeBannerConfigUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(transform: (HomeBannerConfig) -> HomeBannerConfig) {
        repository.updateBanner(transform)
    }
}

class UpdateHomeLayoutConfigUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(transform: (HomeLayoutConfig) -> HomeLayoutConfig) {
        repository.updateLayout(transform)
    }
}

class SaveHomeBannerImageUseCase(
    private val repository: HomeCustomizationRepository,
) {
    suspend operator fun invoke(uri: Uri): Result<HomeBannerConfig> = repository.saveBannerImageFromUri(uri)
}

class ClearHomeBannerImageUseCase(
    private val repository: HomeCustomizationRepository,
) {
    suspend operator fun invoke() {
        repository.clearBannerImage()
    }
}

class SaveHomeTitleImageUseCase(
    private val repository: HomeCustomizationRepository,
) {
    suspend operator fun invoke(uri: Uri): Result<HomeHeaderConfig> = repository.saveTitleImageFromUri(uri)
}

class ClearHomeTitleImageUseCase(
    private val repository: HomeCustomizationRepository,
) {
    suspend operator fun invoke() {
        repository.clearTitleImage()
    }
}

class MoveHomeCardUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(cardId: HomeCardId, delta: Int) {
        repository.moveCard(cardId, delta)
    }
}

class SetHomeCardVisibleUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(cardId: HomeCardId, visible: Boolean) {
        repository.setCardVisible(cardId, visible)
    }
}

class SetHomeInfoRowVisibleUseCase(
    private val repository: HomeCustomizationRepository,
) {
    operator fun invoke(rowId: HomeInfoRowId, visible: Boolean) {
        repository.setInfoRowVisible(rowId, visible)
    }
}

class ResetHomeCustomizationUseCase(
    private val repository: HomeCustomizationRepository,
) {
    suspend operator fun invoke() {
        repository.resetAll()
    }
}

class ExportThemeBundleToUriUseCase(
    private val repository: ThemeBundleRepository,
) {
    suspend operator fun invoke(
        destinationUri: Uri,
        metadata: ThemeBundleExportMetadata,
    ): Result<Unit> = repository.exportToUri(destinationUri, metadata)
}

class ExportThemeBundleToDownloadsUseCase(
    private val repository: ThemeBundleRepository,
) {
    suspend operator fun invoke(
        metadata: ThemeBundleExportMetadata,
    ): Result<Uri> = repository.exportToDownloads(metadata)
}

class PrepareThemeBundleImportUseCase(
    private val repository: ThemeBundleRepository,
) {
    suspend operator fun invoke(sourceUri: Uri): Result<PreparedThemeBundle> = repository.prepareImport(sourceUri)
}

class ApplyThemeBundleImportUseCase(
    private val repository: ThemeBundleRepository,
) {
    suspend operator fun invoke(
        prepared: PreparedThemeBundle,
        selectedParts: Set<ThemeBundlePart>,
    ): Result<Unit> = repository.applyImport(prepared, selectedParts)
}

class DiscardPreparedThemeBundleUseCase(
    private val repository: ThemeBundleRepository,
) {
    operator fun invoke(prepared: PreparedThemeBundle) {
        repository.discardPrepared(prepared)
    }
}

class SuggestThemeBundleFileNameUseCase(
    private val repository: ThemeBundleRepository,
) {
    operator fun invoke(themeName: String): String = repository.suggestedExportFileName(themeName)
}
