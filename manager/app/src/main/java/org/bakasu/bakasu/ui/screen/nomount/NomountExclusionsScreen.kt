package org.bakasu.bakasu.ui.screen.nomount

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.itos.coui.button.CouiButtonDefaults
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.checkbox.Checkbox as CouiCheckbox
import com.itos.coui.textfield.UnderlinedTextField
import kotlinx.coroutines.launch
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.PackageIcon
import org.bakasu.bakasu.ui.component.coui.ManagerActionButton
import org.bakasu.bakasu.ui.component.coui.ManagerPageScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.settings.SettingsBaseWidget
import org.bakasu.bakasu.ui.component.settings.SettingsSwitchWidget
import org.bakasu.bakasu.ui.component.settings.lazySegmentColumn
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.util.appStringResource
import org.bakasu.bakasu.ui.viewmodel.NomountViewModel
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NomountExclusionsScreen() {
    val navigator = LocalNavigator.current
    val viewModel = koinViewModel<NomountViewModel>()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var searchQuery by remember { mutableStateOf("") }
    val initialUids = state.status?.uids.orEmpty()
    val selectedUids = remember(initialUids) {
        mutableStateListOf<Int>().apply { addAll(initialUids.distinct()) }
    }

    LaunchedEffect(Unit) {
        viewModel.loadApps()
    }

    LaunchedEffect(state.exclusionsSaved) {
        if (state.exclusionsSaved) {
            viewModel.consumeExclusionsSaved()
            navigator.pop()
        }
    }

    val filteredApps = remember(state.apps, state.showSystemApps, searchQuery) {
        state.apps.filter { app ->
            (state.showSystemApps || !app.isSystem) &&
                (
                    searchQuery.isBlank() ||
                        app.label.contains(searchQuery, ignoreCase = true) ||
                        app.packageName.contains(searchQuery, ignoreCase = true) ||
                        app.uid.toString() == searchQuery.trim()
                    )
        }
    }

    ManagerPageScaffold(
        title = appStringResource(R.string.nomount_exclusions_title),
        onBack = { navigator.pop() },
        scrollable = false,
        actions = {
            ManagerTopBarButton(onClick = { viewModel.loadApps(force = true) }, enabled = !state.appsLoading) {
                Icon(Icons.Filled.Refresh, appStringResource(R.string.nomount_refresh))
            }
            ManagerTopBarButton(
                onClick = { viewModel.saveExclusions(selectedUids.toList()) },
                enabled = !state.isWriting,
            ) {
                Icon(Icons.Filled.Save, appStringResource(R.string.save))
            }
        },
    ) { contentModifier ->
        Column(modifier = contentModifier.fillMaxSize()) {
            UnderlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(appStringResource(R.string.search_apps)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ManagerActionButton(
                    onClick = {
                        scope.launch {
                            val umountUids = viewModel.profileExcludedUids(state.showSystemApps)
                            selectedUids.clear()
                            selectedUids.addAll(umountUids.distinct())
                        }
                    },
                    modifier = Modifier.weight(1f),
                    style = CouiButtonStyle.Secondary,
                    colors = CouiButtonDefaults.secondaryColors(),
                ) {
                    Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = appStringResource(R.string.nomount_auto_umount_uids),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                ManagerActionButton(
                    onClick = { selectedUids.clear() },
                    style = CouiButtonStyle.Secondary,
                    colors = CouiButtonDefaults.secondaryColors(),
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = appStringResource(R.string.clear),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }

            SettingsSwitchWidget(
                title = appStringResource(R.string.show_system_apps),
                checked = state.showSystemApps,
                onCheckedChange = { viewModel.setShowSystemApps(it) },
            )

            if (state.appsLoading && filteredApps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp + bottomInset),
                ) {
                    lazySegmentColumn(
                        items = filteredApps,
                        key = { _, app -> app.uid },
                    ) { _, app ->
                        val checked = app.uid in selectedUids
                        SettingsBaseWidget(
                            title = app.label,
                            description = "${app.packageName} (UID ${app.uid})",
                            leadingContent = {
                                PackageIcon(
                                    packageName = app.packageName,
                                    contentDescription = app.label,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape),
                                )
                            },
                            onClick = {
                                if (checked) {
                                    selectedUids.remove(app.uid)
                                } else {
                                    selectedUids.add(app.uid)
                                }
                            },
                        ) {
                            CouiCheckbox(
                                checked = checked,
                                enabled = true,
                            )
                        }
                    }
                }
            }
        }
    }
}
