package org.bakasu.bakasu.ui.component.dialog

import android.content.res.Configuration
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.dialog.CouiDialogAction
import com.itos.coui.dialog.CouiDialogDefaults
import com.itos.coui.dialog.Dialog as CouiDialog
import com.itos.coui.dialog.LoadingDialog as CouiLoadingDialog
import com.itos.coui.menu.rememberCouiWindowBackdrop
import com.itos.coui.theme.CouiTheme
import org.bakasu.bakasu.R
import org.bakasu.bakasu.domain.model.DocumentFormat
import org.bakasu.bakasu.domain.model.ModuleReadme
import org.bakasu.bakasu.ui.component.ConfirmDialogVisuals
import org.bakasu.bakasu.ui.component.GithubMarkdown
import org.bakasu.bakasu.ui.component.MarkdownContent
import org.bakasu.bakasu.ui.util.appStringResource

@Composable
fun LoadingDialogCoui(visible: Boolean) {
    val backdrop = rememberCouiWindowBackdrop()
    CouiLoadingDialog(
        visible = visible,
        message = appStringResource(R.string.processing),
        backdrop = backdrop,
        material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
            CouiDialogDefaults.material(CouiTheme.isDark)
        } else {
            null
        },
    )
}

@Composable
internal fun ConfirmDialogCoui(
    visible: Boolean,
    visuals: ConfirmDialogVisuals,
    confirm: () -> Unit,
    dismiss: () -> Unit,
) {
    val confirmText = visuals.confirm ?: appStringResource(android.R.string.ok)
    val dismissText = visuals.dismiss ?: appStringResource(android.R.string.cancel)
    val backdrop = rememberCouiWindowBackdrop()
    val material = if (backdrop != null && CouiDialogDefaults.isMaterialSupported()) {
        CouiDialogDefaults.material(CouiTheme.isDark)
    } else {
        null
    }
    val useRichContent = visuals.isHtml || visuals.isMarkdown || visuals.document != null
    CouiDialog(
        visible = visible,
        onDismissRequest = { if (visible) dismiss() },
        title = visuals.title,
        message = visuals.content.takeUnless { useRichContent },
        confirmAction = CouiDialogAction(
            text = confirmText,
            onClick = confirm,
            enabled = visible,
            style = CouiButtonStyle.Primary,
        ),
        dismissAction = CouiDialogAction(
            text = dismissText,
            onClick = dismiss,
            enabled = visible,
        ),
        backdrop = backdrop,
        material = material,
    ) {
        if (useRichContent) {
            val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
            val viewport = (
                if (landscape) {
                    CouiDialogDefaults.landscapeMaxHeight
                } else {
                    CouiDialogDefaults.maxHeight
                }
                ) - 160.dp
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = viewport)
                    .padding(
                        start = CouiDialogDefaults.contentPadding,
                        end = CouiDialogDefaults.contentPadding,
                        top = CouiDialogDefaults.titleBottom,
                        bottom = CouiDialogDefaults.messageBottom,
                    ),
            ) {
                item {
                    val document = visuals.document
                    when {
                        document != null -> {
                            GithubMarkdown(
                                document = document,
                                backgroundColor = CouiTheme.colorScheme.surface,
                            )
                        }

                        visuals.isHtml -> {
                            GithubMarkdown(
                                document = ModuleReadme(
                                    visuals.content,
                                    "https://appassets.androidplatform.net/",
                                    DocumentFormat.HTML,
                                ),
                                backgroundColor = CouiTheme.colorScheme.surface,
                            )
                        }

                        else -> {
                            MarkdownContent(content = visuals.content)
                        }
                    }
                }
            }
        }
    }
}
