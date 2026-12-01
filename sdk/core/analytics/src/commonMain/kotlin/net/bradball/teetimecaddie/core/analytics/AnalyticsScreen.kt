package net.bradball.teetimecaddie.core.analytics

/**
 * Represents the different types of screens that can be tracked in analytics.
 *
 * This enum categorizes screens by their presentation style, which can be useful
 * for filtering and analyzing user navigation patterns.
 *
 * @property displayName The human-readable name of the screen type
 */
enum class ScreenType(val displayName: String) {
    /** A full-screen view */
    SCREEN("Screen"),
    /** A modal dialog that overlays other content */
    MODAL_DIALOG("Modal"),

    /** A bottom sheet that slides up from the bottom of the screen */
    BOTTOM_SHEET("Bottom Sheet")
}

/**
 * Base class for defining screen views to be tracked in analytics.
 *
 * Each screen in the application should have a corresponding `AnalyticsScreen` subclass
 * that defines its name and any relevant parameters. When a user navigates to a screen,
 * create an instance of the appropriate subclass and pass it to `EventManager.logScreenView()`.
 *
 * ## Creating Screen Definitions
 *
 * Define screen classes as `data class` subclasses of `AnalyticsScreen`.
 *
 * We use data classes because screens built with the same arguments must be equal, with equal hash
 * codes. Callers may key screen-view logging on the screen value, so if we used regular classes, they
 * would get re-logged every time the screen recomposes. Using data classes ensures equal hashes
 * so LaunchedEffects and such won't refire and trigger multiple logs of the same view.
 *
 * ```kotlin
 * data class MyScreen(override val viewName: String, val userId: String? = null) : AnalyticsScreen() {
 *     override val name = "MyScreen"
 *     override val parameters = buildMap {
 *         userId?.let { put("user_id", it) }
 *     }
 * }
 * ```
 *
 * ## Logging Screen Views
 *
 * In your UI code, create and log the screen when it appears:
 *
 * ```kotlin
 * val screen = MyScreen(viewName = "my_screen_view", userId = currentUserId)
 * eventManager.logScreenView(screen)
 * ```
 *
 * @property name The logical name of the screen, typically matching the class or feature name
 * @property viewName The technical view identifier, often matching the UI component name
 * @property parameters Additional key-value pairs providing context about the screen view
 */
sealed class AnalyticsScreen {
    abstract val name: String
    abstract val viewName: String
    open val parameters: Map<String, String> = mapOf()

    /** Represents no screen. Use this for screens that should not be logged as screen views. */
    data object None: AnalyticsScreen() {
        override val name = ""
        override val viewName = ""
    }

    /**
     * The combined email + password screen that starts both sign-in and sign-up.
     *
     * Named for the screen, not the step — `LoginScreen` / `LoginScreen.swift`. Distinct from
     * [AnalyticsEvent.Login], which fires on a successful sign-in; this one logs the screen being
     * looked at, whichever of the two buttons is eventually tapped.
     */
    data class Login(override val viewName: String): AnalyticsScreen() {
        override val name = "Login"
    }

    /**
     * Step two of sign-up: name, phone number and an optional photo.
     *
     * Named for the screen, not the step — `CreateAccountScreen` / `CreateAccountScreen.swift`.
     * Distinct from [AnalyticsEvent.CreateAccount], which fires once the profile is saved; this
     * one logs the screen being looked at.
     */
    data class CreateAccount(override val viewName: String): AnalyticsScreen() {
        override val name = "CreateAccount"
    }

    /** The signed-in person's own profile tab. */
    data class Profile(override val viewName: String): AnalyticsScreen() {
        override val name = "Profile"
    }

    /** The Games tab: the signed-in person's upcoming games, or the empty state. */
    data class Games(override val viewName: String): AnalyticsScreen() {
        override val name = "Games"
    }

    /** The form for creating and publishing a new game. */
    data class NewGame(override val viewName: String): AnalyticsScreen() {
        override val name = "NewGame"
    }

    /** A single game's details. */
    data class GameDetails(override val viewName: String): AnalyticsScreen() {
        override val name = "GameDetails"
    }
}