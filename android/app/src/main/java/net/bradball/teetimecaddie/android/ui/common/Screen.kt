package net.bradball.teetimecaddie.android.ui.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import net.bradball.teetimecaddie.android.analytics.LocalEventManager
import net.bradball.teetimecaddie.core.analytics.AnalyticsScreen

/**
 * Wrapper for a screen of content. It handles screen-level work, including logging a screen view
 * through the [LocalEventManager], and draws [content] on a [Surface].
 *
 * @param screen The screen to log. It is logged once when this composes, and again only when the
 *   value changes, not on every recomposition.
 * @param modifier Modifier for the surface.
 * @param color The surface's background color. Defaults to the theme's `surface`.
 * @param contentColor The preferred color for content on the surface. Defaults to the one that goes
 *   with [color].
 * @param content The screen's content.
 */
@Composable
fun Screen(
    screen: AnalyticsScreen,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    content: @Composable ()->Unit) {

    val eventManager = LocalEventManager.current
    LaunchedEffect(screen) {
        eventManager.logScreenView(screen)
    }

    Surface(modifier, color = color, contentColor = contentColor) {
        content()
    }
}
