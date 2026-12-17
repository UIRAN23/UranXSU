package org.bakasu.bakasu.ui.screen.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.LocalPolice
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.layout.Divider as CouiDivider
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.ui.compose.util.author
import com.mikepenz.aboutlibraries.util.withJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedItem
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.screen.LabelText
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.appStringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpenSourceLicenseScreen() {
    val navigator = LocalNavigator.current
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val context = LocalContext.current
    val libraries by produceState(initialValue = Libs(emptyList(), emptySet()), context) {
        value = withContext(Dispatchers.IO) {
            Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
        }
    }

    var selectedLibrary by remember { mutableStateOf<Library?>(null) }
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.open_source_license),
                navigationIcon = {
                    AppBackButton(onClick = { navigator.pop() })
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBarScrollBehavior = scrollBehavior,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            overscrollEffect = rememberManagerOverscrollEffect(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                start = ScreenEdgePadding,
                end = ScreenEdgePadding,
                bottom = navBarBottom + 24.dp,
            ),
        ) {
            itemsIndexed(
                items = libraries.libraries,
                key = { index, lib -> "${lib.uniqueId}-$index" },
            ) { index, lib ->
                CouiSegmentedItem(index = index, count = libraries.libraries.size) {
                    if (index > 0) CouiDivider()
                    CouiSegmentedListItem(
                        headlineContent = { Text(lib.name) },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                lib.author.takeIf { it.isNotBlank() }?.let { Text(it) }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    lib.licenses.forEach {
                                        LabelText(it.name)
                                    }
                                }
                            }
                        },
                        trailingContent = lib.artifactVersion?.let { ver ->
                            {
                                Text(
                                    text = ver,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        onClick = { selectedLibrary = lib },
                    )
                }
            }
        }

        selectedLibrary?.let { library ->
            val uriHandler = LocalUriHandler.current
            val backdrop = rememberCouiWindowBackdrop()
            val websiteUrl = library.website?.takeIf { it.isNotBlank() }

            CouiDialog(
                visible = true,
                onDismissRequest = { selectedLibrary = null },
                title = library.name,
                confirmAction = if (websiteUrl != null) {
                    CouiDialogAction(
                        text = appStringResource(R.string.visit_home_page),
                        onClick = { uriHandler.openUri(websiteUrl) },
                        style = CouiButtonStyle.Primary,
                    )
                } else {
                    CouiDialogAction(
                        text = appStringResource(android.R.string.ok),
                        onClick = { selectedLibrary = null },
                        style = CouiButtonStyle.Primary,
                    )
                },
                dismissAction = if (websiteUrl != null) {
                    CouiDialogAction(
                        text = appStringResource(android.R.string.cancel),
                        onClick = { selectedLibrary = null },
                    )
                } else {
                    null
                },
                backdrop = backdrop,
                material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
                    CouiDialogDefaults.material(CouiTheme.isDark)
                } else {
                    null
                },
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .padding(
                            start = CouiDialogDefaults.contentPadding,
                            end = CouiDialogDefaults.contentPadding,
                            top = CouiDialogDefaults.titleBottom,
                            bottom = CouiDialogDefaults.messageBottom,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        WarningCard(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            renderBackground = false,
                            icon = {
                                Icon(
                                    imageVector = Icons.TwoTone.LocalPolice,
                                    contentDescription = null,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            message = appStringResource(
                                R.string.license,
                                library.licenses.joinToString(separator = ", ") { it.name },
                            ),
                        )
                    }

                    items(library.licenses.toList()) { license ->
                        CouiCardFrame(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceBright,
                            renderBackgroundBlur = false,
                            onClick = license.url?.takeIf { it.isNotBlank() }?.let { url ->
                                { uriHandler.openUri(url) }
                            },
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = license.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CouiTheme.colorScheme.controlAccent,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = license.licenseContent
                                        ?: appStringResource(R.string.no_license_text),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
