package net.bradball.teetimecaddie.android.ui.common.appBars

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import net.bradball.teetimecaddie.android.theme.MyApplicationTheme
import net.bradball.teetimecaddie.android.ui.common.icons.TtcIcons
import net.bradball.teetimecaddie.android.ui.common.preview.ComponentPreviews
import net.bradball.teetimecaddie.core.models.GR

/**
 * The back arrow at the start of [TtcTopAppBar] and [TtcCenteredTopAppBar], so every screen that
 * leaves the same way shows the same icon and label.
 *
 * @param onClick Called when the arrow is tapped.
 */
@Composable
internal fun AppBarBackButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            painter = TtcIcons.ARROW_BACK.painter,
            contentDescription = stringResource(GR.strings.back.resourceId),
        )
    }
}

@ComponentPreviews
@Composable
private fun AppBarBackButtonPreview() {
    MyApplicationTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AppBarBackButton(onClick = {})
        }
    }
}
