package org.bakasu.bakasu.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.data.theme.MediaAssetSniffer
import org.bakasu.bakasu.domain.model.BackgroundMediaType
import org.bakasu.bakasu.domain.model.HomeCardId
import org.bakasu.bakasu.domain.model.HomeCustomizationState
import org.bakasu.bakasu.domain.model.HomeInfoRowId
import org.bakasu.bakasu.domain.model.HomeStatusAlignment
import org.bakasu.bakasu.domain.model.HomeStatusBannerStyle
import org.bakasu.bakasu.domain.usecase.ClearHomeBannerImageUseCase
import org.bakasu.bakasu.domain.usecase.ClearHomeTitleImageUseCase
import org.bakasu.bakasu.domain.usecase.MoveHomeCardUseCase
import org.bakasu.bakasu.domain.usecase.ObserveHomeCustomizationUseCase
import org.bakasu.bakasu.domain.usecase.ResetHomeCustomizationUseCase
import org.bakasu.bakasu.domain.usecase.SaveHomeBannerImageUseCase
import org.bakasu.bakasu.domain.usecase.SaveHomeTitleImageUseCase
import org.bakasu.bakasu.domain.usecase.SetHomeCardVisibleUseCase
import org.bakasu.bakasu.domain.usecase.SetHomeInfoRowVisibleUseCase
import org.bakasu.bakasu.domain.usecase.UpdateHomeBannerConfigUseCase
import org.bakasu.bakasu.domain.usecase.UpdateHomeHeaderConfigUseCase

sealed interface HomeCustomizationEvent {
    data class LaunchBannerCrop(
        val sourceUri: Uri,
        val aspectRatioX: Float,
        val aspectRatioY: Float,
        val maxSizeX: Int,
        val maxSizeY: Int,
    ) : HomeCustomizationEvent

    data object BannerImageSaved : HomeCustomizationEvent
    data object BannerImageRemoved : HomeCustomizationEvent
    data object TitleImageSaved : HomeCustomizationEvent
    data object TitleImageRemoved : HomeCustomizationEvent
    data object ResetCompleted : HomeCustomizationEvent
    data class Error(val detail: String? = null) : HomeCustomizationEvent
}

class HomeCustomizationViewModel(
    observeHomeCustomization: ObserveHomeCustomizationUseCase,
    private val updateHeaderConfig: UpdateHomeHeaderConfigUseCase,
    private val updateBannerConfig: UpdateHomeBannerConfigUseCase,
    private val saveBannerImage: SaveHomeBannerImageUseCase,
    private val clearBannerImage: ClearHomeBannerImageUseCase,
    private val saveTitleImage: SaveHomeTitleImageUseCase,
    private val clearTitleImage: ClearHomeTitleImageUseCase,
    private val moveHomeCard: MoveHomeCardUseCase,
    private val setHomeCardVisible: SetHomeCardVisibleUseCase,
    private val setHomeInfoRowVisible: SetHomeInfoRowVisibleUseCase,
    private val resetHomeCustomization: ResetHomeCustomizationUseCase,
    private val sniffer: MediaAssetSniffer,
) : ViewModel() {
    val uiState: StateFlow<HomeCustomizationState> = observeHomeCustomization()

    private val mutableEvents = MutableSharedFlow<HomeCustomizationEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HomeCustomizationEvent> = mutableEvents.asSharedFlow()

    // Header (Top Bar Title Image/GIF) controls
    fun setUseTitleImage(enabled: Boolean) {
        updateHeaderConfig { it.copy(useTitleImage = enabled && !it.titleImageUri.isNullOrBlank()) }
    }

    fun onTitleImagePicked(uri: Uri) {
        viewModelScope.launch {
            saveTitleImage(uri)
                .onSuccess { mutableEvents.tryEmit(HomeCustomizationEvent.TitleImageSaved) }
                .onFailure { mutableEvents.tryEmit(HomeCustomizationEvent.Error(it.message)) }
        }
    }

    fun removeTitleImage() {
        viewModelScope.launch {
            clearTitleImage()
            mutableEvents.tryEmit(HomeCustomizationEvent.TitleImageRemoved)
        }
    }

    fun setTitleDayOpacity(value: Float) {
        updateHeaderConfig { it.copy(titleDayOpacity = value) }
    }

    fun setTitleNightOpacity(value: Float) {
        updateHeaderConfig { it.copy(titleNightOpacity = value) }
    }

    fun setTitleDim(value: Float) {
        updateHeaderConfig { it.copy(titleDim = value) }
    }

    fun setTitleOffsetX(value: Float) {
        updateHeaderConfig { it.copy(titleOffsetX = value) }
    }

    fun setTitleHeightDp(heightDp: Int) {
        updateHeaderConfig { it.copy(titleHeightDp = heightDp) }
    }

    // Banner controls
    fun setBannerStyle(style: HomeStatusBannerStyle) {
        updateBannerConfig { it.copy(style = style) }
    }

    fun setBannerImageEnabled(enabled: Boolean) {
        updateBannerConfig { it.copy(bannerImageEnabled = enabled && !it.bannerImageUri.isNullOrBlank()) }
    }

    fun onBannerImagePicked(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        val currentStyle = uiState.value.banner.style
        viewModelScope.launch {
            val sniffed = withContext(Dispatchers.IO) {
                sniffer.sniffUri(appContext, uri)
            }
            when (sniffed?.mediaType) {
                BackgroundMediaType.ANIMATED_IMAGE -> {
                    // Animated GIF/WebP must bypass uCrop to preserve animation frames
                    saveBannerImage(uri)
                        .onSuccess { mutableEvents.tryEmit(HomeCustomizationEvent.BannerImageSaved) }
                        .onFailure { mutableEvents.tryEmit(HomeCustomizationEvent.Error(it.message)) }
                }

                BackgroundMediaType.STATIC_IMAGE -> {
                    val isSquare = currentStyle == HomeStatusBannerStyle.GRID_SPLIT
                    mutableEvents.tryEmit(
                        HomeCustomizationEvent.LaunchBannerCrop(
                            sourceUri = uri,
                            aspectRatioX = if (isSquare) 1f else 2.2f,
                            aspectRatioY = 1f,
                            maxSizeX = if (isSquare) 1024 else 1760,
                            maxSizeY = if (isSquare) 1024 else 800,
                        ),
                    )
                }

                else -> {
                    mutableEvents.tryEmit(HomeCustomizationEvent.Error())
                }
            }
        }
    }

    fun saveCroppedBannerImage(uri: Uri) {
        viewModelScope.launch {
            saveBannerImage(uri)
                .onSuccess { mutableEvents.tryEmit(HomeCustomizationEvent.BannerImageSaved) }
                .onFailure { mutableEvents.tryEmit(HomeCustomizationEvent.Error(it.message)) }
        }
    }

    fun removeBannerImage() {
        viewModelScope.launch {
            clearBannerImage()
            mutableEvents.tryEmit(HomeCustomizationEvent.BannerImageRemoved)
        }
    }

    fun setBannerHeightDp(heightDp: Int) {
        updateBannerConfig { it.copy(heightDp = heightDp) }
    }

    fun setBannerOpacity(value: Float) {
        updateBannerConfig { it.copy(opacity = value) }
    }

    fun setBannerDualOpacity(enabled: Boolean) {
        updateBannerConfig { it.copy(dualOpacity = enabled) }
    }

    fun setBannerDayOpacity(value: Float) {
        updateBannerConfig { it.copy(dayOpacity = value) }
    }

    fun setBannerNightOpacity(value: Float) {
        updateBannerConfig { it.copy(nightOpacity = value) }
    }

    fun setBannerDim(value: Float) {
        updateBannerConfig { it.copy(dim = value) }
    }

    fun setBannerCustomTitle(title: String) {
        updateBannerConfig { it.copy(customTitle = title.trim()) }
    }

    fun setBannerCustomSubtitle(subtitle: String) {
        updateBannerConfig { it.copy(customSubtitle = subtitle.trim()) }
    }

    fun setBannerHideIcon(hide: Boolean) {
        updateBannerConfig { it.copy(hideIcon = hide) }
    }

    fun setBannerHideText(hide: Boolean) {
        updateBannerConfig { it.copy(hideText = hide) }
    }

    fun setBannerHideModeBadges(hide: Boolean) {
        updateBannerConfig { it.copy(hideModeBadges = hide) }
    }

    fun setBannerPillAlignment(alignment: HomeStatusAlignment) {
        updateBannerConfig { it.copy(pillAlignment = alignment) }
    }

    fun setBannerPillScale(scale: Float) {
        updateBannerConfig { it.copy(pillScale = scale) }
    }

    fun setBannerWidthFraction(fraction: Float) {
        updateBannerConfig { it.copy(bannerWidthFraction = fraction) }
    }

    // Layout controls
    fun moveCardUp(cardId: HomeCardId) {
        moveHomeCard(cardId, -1)
    }

    fun moveCardDown(cardId: HomeCardId) {
        moveHomeCard(cardId, 1)
    }

    fun setCardVisible(cardId: HomeCardId, visible: Boolean) {
        setHomeCardVisible(cardId, visible)
    }

    fun setInfoRowVisible(rowId: HomeInfoRowId, visible: Boolean) {
        setHomeInfoRowVisible(rowId, visible)
    }

    fun resetAll() {
        viewModelScope.launch {
            resetHomeCustomization()
            mutableEvents.tryEmit(HomeCustomizationEvent.ResetCompleted)
        }
    }
}
