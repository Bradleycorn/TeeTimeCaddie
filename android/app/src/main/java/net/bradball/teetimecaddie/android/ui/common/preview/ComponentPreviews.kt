package net.bradball.teetimecaddie.android.ui.common.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Light and dark previews of a component, each with `showBackground` set.
 *
 * `@PreviewLightDark` would be the obvious choice but cannot set `showBackground`, so a component
 * with no background of its own would render on a transparent canvas. For a full screen, use
 * [ScreenPreviews].
 */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ComponentPreviews
