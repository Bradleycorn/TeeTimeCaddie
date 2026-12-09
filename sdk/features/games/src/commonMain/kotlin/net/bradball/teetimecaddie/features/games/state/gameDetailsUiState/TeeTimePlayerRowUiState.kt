package net.bradball.teetimecaddie.features.games.state.gameDetailsUiState

import net.bradball.teetimecaddie.core.models.AvatarTone
import net.bradball.teetimecaddie.core.models.LocalizedText

/**
 * One row of a tee time's roster.
 *
 * @property id Identifies the person on the roster: their phone number, digits only (an invitee's
 *   is the number they were invited by). Every row has one, including a seat filled for someone
 *   before they had an account. Pass it back when the row is tapped.
 * @property initial The letter in the person's avatar.
 * @property name The person's full name, as shown for everyone but the signed-in player.
 * @property tone The avatar's color: the organizer's gold, or the person's own color from their
 *   name, which matches the one they had on the New game screen.
 * @property status Where they stand, which decides the row's label.
 * @property viewerName Set only on the signed-in player's own row in the invitee view, which
 *   shows this in place of [name]: their first name, marked "Dana (you)". The organizer's own row
 *   keeps their name and the "Organizer" label.
 * @property canRsvp Whether the organizer can record this person's answer from the row: true only
 *   in the organizer's view, on an invitee who hasn't answered. Such a row shows a "more" button,
 *   and tapping it or the row opens the response sheet for [id]. Every other row has no "more"
 *   button and does nothing when tapped.
 */
data class TeeTimePlayerRowUiState(
    val id: String,
    val initial: String,
    val name: String,
    val tone: AvatarTone,
    val status: TeeTimePlayerStatus,
    val viewerName: LocalizedText? = null,
    val canRsvp: Boolean = false
)

/** Where a person on a tee time's roster stands, which decides how their row is labelled. */
enum class TeeTimePlayerStatus {
    /** Organized the game, and holds a slot. Labelled "Organizer". */
    ORGANIZER,

    /** Holds a slot: said yes to their invitation, or was added without one. Labelled "Confirmed". */
    CONFIRMED,

    /** Invited, and hasn't answered. Labelled "Invited". */
    INVITED
}
