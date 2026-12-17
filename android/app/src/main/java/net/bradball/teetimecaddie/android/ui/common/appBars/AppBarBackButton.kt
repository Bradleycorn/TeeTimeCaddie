package net.bradball.teetimecaddie.android.ui.common.appBars

import android.content.res.Configuration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import net.bradball.teetimecaddie.android.theme.MyApplicationTheme
import net.bradball.teetimecaddie.android.ui.common.icons.TtcIcons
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

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AppBarBackButtonPreview() {
    MyApplicationTheme {
        Surface(color = MaterialTheme.colorScheme.surface) {
            AppBarBackButton(onClick = {})
        }
    }
}
