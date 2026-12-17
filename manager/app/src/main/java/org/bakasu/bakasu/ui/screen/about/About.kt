package org.bakasu.bakasu.ui.screen.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.twotone.ChevronRight
import androidx.compose.material.icons.twotone.Code
import androidx.compose.material.icons.twotone.Copyright
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.BuildConfig
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.WarningCard
import org.bakasu.bakasu.ui.component.coui.CouiCardFrame
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedColumn
import org.bakasu.bakasu.ui.component.coui.CouiSegmentedListItem
import org.bakasu.bakasu.ui.component.coui.ExpressiveScaffold
import org.bakasu.bakasu.ui.component.coui.ManagerLargeTopAppBar
import org.bakasu.bakasu.ui.component.coui.rememberManagerOverscrollEffect
import org.bakasu.bakasu.ui.component.coui.rememberManagerTopBarScrollBehavior
import org.bakasu.bakasu.ui.component.settings.AppBackButton
import org.bakasu.bakasu.ui.navigation.LocalNavigator
import org.bakasu.bakasu.ui.navigation.Navigator
import org.bakasu.bakasu.ui.navigation.Route
import org.bakasu.bakasu.ui.theme.ScreenEdgePadding
import org.bakasu.bakasu.ui.util.appStringResource

@Composable
fun AboutScreen() {
    val navigator = LocalNavigator.current
    val scrollBehavior = rememberManagerTopBarScrollBehavior()
    val uriHandler = LocalUriHandler.current
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ExpressiveScaffold(
        topBar = {
            ManagerLargeTopAppBar(
                title = appStringResource(R.string.about),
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
            item(key = "status") {
                Box(modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)) {
                    StatusCard()
                }
            }

            item(key = "icon_notice") {
                WarningCard(
                    modifier = Modifier.padding(bottom = 12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    message = AnnotatedString.fromHtml(
                        htmlString = appStringResource(
                            R.string.about_app_icon,
                            "<b><a href=\"https://github.com/OukaroMF\">OukaroMF</a></b>",
                        ),
                        linkStyles = TextLinkStyles(
                            style = SpanStyle(
                                color = CouiTheme.colorScheme.controlAccent,
                                textDecoration = TextDecoration.Underline,
                            ),
                            pressedStyle = SpanStyle(
                                color = CouiTheme.colorScheme.controlAccent,
                                background = MaterialTheme.colorScheme.secondaryContainer,
                                textDecoration = TextDecoration.Underline,
                            ),
                        ),
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.TwoTone.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }

            item(key = "links") {
                CouiSegmentedColumn(
                    title = appStringResource(R.string.about),
                ) {
                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.Code, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.get_source_code)) },
                            supportingContent = { Text(appStringResource(R.string.get_source_code_detail)) },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.TwoTone.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = { uriHandler.openUri("https://github.com/UIRAN23/UranXSU") },
                        )
                    }
                    item {
                        CouiSegmentedListItem(
                            leadingContent = { Icon(Icons.TwoTone.Copyright, contentDescription = null) },
                            headlineContent = { Text(appStringResource(R.string.open_source_license)) },
                            supportingContent = {
                                Text(appStringResource(R.string.open_source_license_settings_description))
                            },
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.TwoTone.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            onClick = { navigator.push(Route.OpenSourceLicense) },
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun AboutScreenPreview() {
    CompositionLocalProvider(
        LocalNavigator provides Navigator(Route.About),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            AboutScreen()
        }
    }
}

@Composable
private fun StatusCard() {
    CouiCardFrame(
        modifier = Modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.secondary) {
                Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Image(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        painter = rememberDrawablePainter(
                            drawable = ContextCompat.getDrawable(
                                LocalContext.current,
                                R.mipmap.ic_launcher,
                            ),
                        ),
                        contentDescription = appStringResource(R.string.app_name),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            ProvideTextStyle(value = MaterialTheme.typography.titleLarge) {
                Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(
                        text = appStringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
