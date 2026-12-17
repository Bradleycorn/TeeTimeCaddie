package net.bradball.teetimecaddie.android.ui.common.sheets

import android.content.res.Configuration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import net.bradball.teetimecaddie.android.theme.MyApplicationTheme
import net.bradball.teetimecaddie.android.ui.common.icons.TtcIcons
import net.bradball.teetimecaddie.core.models.GR

/**
 * The design's ✕ for the end of a [TtcBottomSheet] header.
 *
 * Pass it as the sheet's `action`, with the `dismiss` the action receives, so the sheet slides away
 * before it is removed:
 * ```kotlin
 * TtcBottomSheet(
 *     title = "Sheet title",
 *     onDismissRequest = { showSheet = false },
 *     action = { dismiss -> TtcBottomSheetCloseButton(onClick = dismiss) },
 * ) { … }
 * ```
 *
 * @param onClick Called when the ✕ is tapped.
 * @param modifier Modifier for the button.
 */
@Composable
fun TtcBottomSheetCloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            painter = TtcIcons.CLOSE.painter,
            contentDescription = stringResource(GR.strings.close.resourceId),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TtcBottomSheetCloseButtonPreview() {
    MyApplicationTheme {
        Surface(color = TtcBottomSheetDefaults.ContainerColor) {
            TtcBottomSheetCloseButton(onClick = {})
        }
    }
}
