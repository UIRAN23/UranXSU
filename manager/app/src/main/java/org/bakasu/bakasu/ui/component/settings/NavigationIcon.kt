package org.bakasu.bakasu.ui.component.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import org.bakasu.bakasu.R
import org.bakasu.bakasu.ui.component.coui.ManagerTopBarButton
import org.bakasu.bakasu.ui.component.coui.TopBarBackButton
import org.bakasu.bakasu.ui.strings.appStringResource

@Composable
fun AppBackButton(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: ImageVector = Icons.AutoMirrored.TwoTone.ArrowBack,
    contentDescription: String = appStringResource(id = R.string.back),
) {
    Row {
        if (icon == Icons.AutoMirrored.TwoTone.ArrowBack) {
            TopBarBackButton(
                onClick = onClick,
                modifier = modifier,
                contentDescription = contentDescription,
            )
        } else {
            ManagerTopBarButton(onClick = onClick, modifier = modifier) {
                Icon(imageVector = icon, contentDescription = contentDescription)
            }
        }
        Spacer(Modifier.size(8.dp))
    }
}
