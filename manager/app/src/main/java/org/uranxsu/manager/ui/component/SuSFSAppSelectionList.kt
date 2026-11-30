package org.uranxsu.manager.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import org.uranxsu.manager.R
import org.uranxsu.manager.domain.model.SuSFSUidFilterApp
import org.uranxsu.manager.ui.component.settings.SegmentedColumn
import org.uranxsu.manager.ui.component.settings.SettingsBaseWidget
import org.uranxsu.manager.ui.component.settings.SettingsSwitchWidget
import org.uranxsu.manager.ui.component.settings.SettingsTextFieldWidget
import org.uranxsu.manager.ui.component.settings.lazySegmentColumn

@Composable
fun SuSFSAppSelectionList(
    nestedScrollConnection: NestedScrollConnection,
    innerPadding: PaddingValues,
    installedApps: List<SuSFSUidFilterApp>,
    appsLoaded: Boolean,
    selected: Set<String>,
    enabled: Boolean,
    onToggle: (String) -> Unit,
    header: @Composable () -> Unit,
) {
    val search = remember { TextFieldState() }
    var showSystemApps by rememberSaveable { mutableStateOf(false) }
    val apps = remember(installedApps, selected, search.text.toString(), showSystemApps) {
        val installed = installedApps.associateBy { it.packageName }
        val missing = (selected - installed.keys).map { SuSFSUidFilterApp(it, it) }
        (missing + installedApps)
            .filter {
                (showSystemApps || !it.isSystem || it.packageName in selected) &&
                    (
                        it.label.contains(search.text, ignoreCase = true) ||
                            it.packageName.contains(search.text, ignoreCase = true)
                        )
            }
            .sortedWith(
                compareByDescending<SuSFSUidFilterApp> { it.packageName in selected }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label },
            )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(nestedScrollConnection),
    ) {
        item { Spacer(Modifier.height(innerPadding.calculateTopPadding())) }
        item {
            header()
        }
        item {
            SegmentedColumn {
                item {
                    SettingsTextFieldWidget(
                        state = search,
                        title = stringResource(R.string.susfs_uid_filter_search),
                        useLabelAsPlaceholder = true,
                        lineLimits = TextFieldLineLimits.SingleLine,
                    )
                }
                item {
                    SettingsSwitchWidget(
                        title = stringResource(R.string.show_system_apps),
                        checked = showSystemApps,
                        onCheckedChange = { showSystemApps = it },
                    )
                }
            }
        }
        if (!appsLoaded) {
            item {
                SegmentedColumn {
                    item {
                        SettingsBaseWidget(
                            title = stringResource(R.string.susfs_uid_filter_loading),
                            iconPlaceholder = false,
                        )
                    }
                }
            }
        } else if (apps.isEmpty()) {
            item {
                SegmentedColumn {
                    item {
                        SettingsBaseWidget(
                            title = stringResource(R.string.search_no_any_match),
                            iconPlaceholder = false,
                        )
                    }
                }
            }
        }
        lazySegmentColumn(items = apps, key = { _, app -> app.packageName }) { _, app ->
            val checked = app.packageName in selected
            SettingsBaseWidget(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    role = Role.Checkbox
                    toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                },
                title = app.label,
                description = app.packageName,
                enabled = enabled && appsLoaded,
                selected = checked,
                leadingContent = {
                    PackageIcon(app.packageName, contentDescription = null, modifier = Modifier.size(40.dp))
                },
                onClick = {
                    onToggle(app.packageName)
                },
            )
        }
        item { Spacer(Modifier.height(innerPadding.calculateBottomPadding())) }
    }
}
