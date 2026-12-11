package net.bradball.teetimecaddie.core.analytics

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.properties.Properties
import kotlinx.serialization.properties.encodeToMap

/**
 * Base class for defining trackable events in the analytics system.
 *
 * Each user action or significant occurrence in the application should have a corresponding
 * `AnalyticsEvent` subclass. Events are automatically serialized and distributed to all
 * registered analytics plugins when logged via `EventManager.logEvent()`.
 *
 * ## Event Types
 *
 * Events are categorized by `EventType`, which helps analytics services understand the nature
 * of the event:
 * - **OPERATION** - User actions like login, registration, or adding content
 * - **NAVIGATION** - Movement between screens (though `AnalyticsScreen` is preferred for this)
 * - **ERROR** - Error conditions (though `logException()` is often more appropriate)
 *
 * ## Creating Event Definitions
 *
 * Define event classes as subclasses of `AnalyticsEvent`. Use `object` for simple events
 * without parameters, and `data class` for events with additional context:
 *
 * !!!kotlin
 * @Serializable
 * object UserLoggedOut : AnalyticsEvent("user_logged_out", EventType.OPERATION)
 *
 * @Serializable
 * data class ItemPurchased(
 *     val itemId: String,
 *     val price: Double,
 *     val currency: String = "USD"
 * ) : AnalyticsEvent("item_purchased", EventType.OPERATION)
 * !!!
 *
 * ## Logging Events
 *
 * Create an instance of your event class and log it:
 *
 * !!!kotlin
 * // Simple event
 * eventManager.logEvent(UserLoggedOut)
 *
 * // Event with parameters
 * val event = ItemPurchased(itemId = "abc123", price = 29.99)
 * eventManager.logEvent(event)
 * !!!
 *
 * ## Serialization
 *
 * All `AnalyticsEvent` subclasses must be annotated with `@Serializable`. Event properties
 * are automatically converted to a map for transmission to analytics services via the `asMap`
 * property.
 *
 * @property name The unique identifier for this event type, used by analytics services
 * @property type The category of event, used for filtering and organization
 * @property asMap A lazily-computed map of all event properties for serialization
 */
@Serializable
sealed class AnalyticsEvent(val name: String, internal val type: EventType) {

    @Serializable
    object Login: AnalyticsEvent("login", EventType.OPERATION)
    @Serializable
    data class FailedLogin(val reason: String? = null): AnalyticsEvent("failed_login", EventType.OPERATION)
    @Serializable
    object CreateAccount: AnalyticsEvent("create_account", EventType.OPERATION)
    @Serializable
    data class FailedRegistration(val reason: String?): AnalyticsEvent("failed_registration", EventType.OPERATION)
    /**
     * The Firebase Auth account was created, but the person has not completed their profile yet.
     * Paired with [CreateAccount] this measures drop-off on the second step of sign-up, which the
     * two-phase flow makes a real risk.
     */
    @Serializable
    object CreateAccountStarted: AnalyticsEvent("create_account_started", EventType.OPERATION)
    /**
     * A sign-up was abandoned after its account was created but before its profile was, and the
     * account was deleted. [reason] says how the person left.
     */
    @Serializable
    data class AbandonedRegistration(val reason: Reason): AnalyticsEvent("abandoned_registration", EventType.OPERATION) {
        /** How the person left the sign-up. */
        @Serializable
        enum class Reason {
            /** They backed out of the profile step. */
            @SerialName("back") BACK,
            /** Their phone number belongs to another account, and they chose to sign in instead. */
            @SerialName("phone_in_use") PHONE_IN_USE
        }
    }
    @Serializable
    object SignOut: AnalyticsEvent("sign_out", EventType.OPERATION)
    /** An organizer published a new Game. [slots] is how many players its tee time holds. */
    @Serializable
    data class PublishGame(val slots: Int): AnalyticsEvent("publish_game", EventType.OPERATION)
    /**
     * An answer to a Game's invitation was saved: yes ([accepted]) or no. [source] says who gave it:
     * the invitee, or the organizer on their behalf.
     */
    @Serializable
    data class AnswerInvite(val accepted: Boolean, val source: Source): AnalyticsEvent("answer_invite", EventType.OPERATION) {
        /** Who answered the invitation. */
        @Serializable
        enum class Source {
            /** The invitee answered their own invitation. */
            @SerialName("player") PLAYER,
            /** The organizer recorded the answer on the invitee's behalf. */
            @SerialName("organizer") ORGANIZER
        }
    }
    /**
     * Yes or No was tapped on a Game's invitation. Logged for every tap, whether or not the answer
     * is then saved; [AnswerInvite] records the ones that were.
     */
    @Serializable
    data class AnswerInviteClick(val response: Response, val source: Source): AnalyticsEvent("answer_invite_click", EventType.CLICK) {
        /** For callers that have the answer as a Boolean: [accepted] is Yes, otherwise No. */
        constructor(accepted: Boolean, source: Source) : this(if (accepted) Response.YES else Response.NO, source)

        @Serializable
        enum class Response {
            @SerialName("yes") YES,
            @SerialName("no") NO
        }
        @Serializable
        enum class Source {
            @SerialName("games_list") GAMES_LIST,
            @SerialName("game_details") GAME_DETAILS
        }
    }
    /**
     * On Game details, the organizer tapped an invitee who hasn't answered, or that invitee's ⋮,
     * opening the sheet that records a response on their behalf.
     */
    @Serializable
    object InviteeRowClick: AnalyticsEvent("invitee_row_click", EventType.CLICK)
    /**
     * Yes or No was tapped in the organizer's response sheet. Logged for every tap, whether or not
     * the answer is then saved; [AnswerInvite] with [AnswerInvite.Source.ORGANIZER] records the ones
     * that were.
     */
    @Serializable
    data class OrganizerResponseClick(val response: Response): AnalyticsEvent("organizer_response_click", EventType.CLICK) {
        /** For callers that have the answer as a Boolean: [accepted] is Yes, otherwise No. */
        constructor(accepted: Boolean) : this(if (accepted) Response.YES else Response.NO)

        /** The option tapped in the sheet. */
        @Serializable
        enum class Response {
            @SerialName("yes") YES,
            @SerialName("no") NO
        }
    }
    /** The organizer's response sheet closed without Yes or No being picked. */
    @Serializable
    object OrganizerResponseSheetDismiss: AnalyticsEvent("organizer_response_sheet_dismiss", EventType.CLICK)
    /** A Game was tapped on the Games tab, opening its details. */
    @Serializable
    object GameListItemClick: AnalyticsEvent("game_list_item_click", EventType.CLICK)
    /** "Try again" was tapped on the Games tab after its games couldn't be loaded. */
    @Serializable
    object GamesListRetryClick: AnalyticsEvent("games_list_retry_click", EventType.CLICK)
    /** The add control on the Games tab was tapped: the FAB or + button, or the empty state's "Create a game". */
    @Serializable
    data class AddGameClick(val source: Source): AnalyticsEvent("add_game_click", EventType.CLICK) {
        @Serializable
        enum class Source {
            @SerialName("add_button") ADD_BUTTON,
            @SerialName("empty_list") EMPTY_LIST
        }
    }
    /** One of the New game screen's player-slot buttons was tapped. [playerCount] is the number tapped. */
    @Serializable
    data class PlayerSlotsClick(
        @SerialName("player_count") val playerCount: Int
    ): AnalyticsEvent("player_slots_click", EventType.CLICK)
    /** The date picker was switched between its calendar and typed-entry modes. */
    @Serializable
    object DateInputToggle: AnalyticsEvent("date_input_toggle", EventType.CLICK)
    /** The time picker was switched between its dial and typed-entry modes. */
    @Serializable
    object TimeInputToggle: AnalyticsEvent("time_input_toggle", EventType.CLICK)
    /** The New game screen's back / Cancel button was tapped, leaving without publishing. */
    @Serializable
    object NewGameCancel: AnalyticsEvent("new_game_cancel", EventType.CLICK)
    /** The New game screen's "Add players" (or "Add more players") button was tapped. */
    @Serializable
    object AddPlayersClick: AnalyticsEvent("add_players_click", EventType.CLICK)
    /** "Choose from contacts" was tapped on the Add players sheet. */
    @Serializable
    object ChooseFromContactsClick: AnalyticsEvent("choose_from_contacts_click", EventType.CLICK)
    /**
     * The Add players sheet's "Add" was tapped for a typed name and number. Logged for every tap,
     * whether or not the entry is valid; [AddManualInvitee] records the ones that were chosen.
     */
    @Serializable
    object AddEnteredPlayerClick: AnalyticsEvent("add_entered_player_click", EventType.CLICK)
    /** A chosen player's chip was tapped in the Add players sheet's tray, removing them. */
    @Serializable
    object UnchoosePlayerClick: AnalyticsEvent("unchoose_player_click", EventType.CLICK)
    /** The Add players sheet's "Add N players" button was tapped. [playerCount] is the N. */
    @Serializable
    data class AddChosenPlayersClick(
        @SerialName("player_count") val playerCount: Int
    ): AnalyticsEvent("add_chosen_players_click", EventType.CLICK)
    /**
     * The Add players sheet was dragged closed or the scrim tapped, discarding the people chosen in
     * it.
     */
    @Serializable
    object AddPlayersSheetDismiss: AnalyticsEvent("add_players_sheet_dismiss", EventType.CLICK)
    /** The people chosen to invite joined a new game's invitees. [playerCount] is how many joined. */
    @Serializable
    data class InvitePlayers(
        @SerialName("player_count") val playerCount: Int
    ): AnalyticsEvent("invite_players", EventType.OPERATION)
    /** An invitee's ✕ was tapped on the New game screen, removing them. */
    @Serializable
    object RemoveInviteeClick: AnalyticsEvent("remove_invitee_click", EventType.CLICK)
    /** The system contact picker closed. [selection] says whether any contacts were picked. */
    @Serializable
    data class ContactPickerDismiss(val selection: Selection): AnalyticsEvent("contact_picker_dismiss", EventType.CLICK) {
        /** Whether the picker closed with any contacts picked. */
        @Serializable
        enum class Selection {
            /** Backed out, or closed with nothing checked. */
            @SerialName("none") NONE,
            /** Closed with one or more contacts checked. */
            @SerialName("some") SOME,
        }
    }
    /**
     * Contacts the organizer picked were added to a new game's invitees, or to the people chosen to
     * invite to it. [pickedCount] is how many contacts were picked; [addedCount] is how many
     * were added, leaving out anyone already invited or selected, the organizer, and contacts
     * without a number a game can be published with.
     */
    @Serializable
    data class AddInvitees(
        @SerialName("picked_count") val pickedCount: Int,
        @SerialName("added_count") val addedCount: Int
    ): AnalyticsEvent("add_invitees", EventType.OPERATION)
    /** Someone entered manually by name and phone number was chosen to invite to a new game. */
    @Serializable
    object AddManualInvitee: AnalyticsEvent("add_manual_invitee", EventType.OPERATION)
    /** A button on the "Publish with no invitees?" alert was tapped. */
    @Serializable
    data class NoInvites(val response: Response): AnalyticsEvent("no_invites", EventType.CLICK) {
        /** Which button closed the alert. */
        @Serializable
        enum class Response {
            @SerialName("edit") KEEP_EDITING,
            @SerialName("publish") PUBLISH_ANYWAY,
        }
    }
    /** A tab in the bottom tab bar was tapped. */
    @Serializable
    data class TabBarClick(val tab: Tab): AnalyticsEvent("tab_bar_click", EventType.CLICK) {
        /** The tabs in the bottom tab bar, as analytics names them. */
        @Serializable
        enum class Tab {
            @SerialName("games") GAMES,
            @SerialName("profile") PROFILE,
        }
    }


    @OptIn(ExperimentalSerializationApi::class)
    val asMap: Map<String, Any> by lazy {
        Properties.encodeToMap(this)
    }
}
