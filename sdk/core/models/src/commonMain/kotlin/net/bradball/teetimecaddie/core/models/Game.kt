package net.bradball.teetimecaddie.core.models

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import net.bradball.teetimecaddie.core.extensions.today

/**
 * A player holding one of a tee time's slots.
 *
 * Carries the player's name and number as well as their id, so a game can be shown without
 * looking each player up. Both are copies taken when the player joined the game.
 *
 * @property playerId The player's Firebase Auth user id, the same as [Player.id]. Null for an
 *   invitee with no account whose Yes the organizer recorded.
 * @property name The player's name, e.g. "Brad Ball": their profile name, or the name the
 *   organizer invited them by when the organizer recorded their Yes.
 * @property phone The player's number, digits only: their profile's, or the one they were invited
 *   by. Identifies a seat that has no [playerId].
 */
data class GamePlayer(
    val playerId: String?,
    val name: String,
    val phone: String
) {
    /** Just the first name: "Brad" from "Brad Ball". */
    val firstName: String
        get() = firstName(name)

    /** The single uppercase letter shown in the player's avatar. */
    val initial: String
        get() = avatarInitial(name)
}

/**
 * One tee time within a game, and the players booked into it.
 *
 * @property time When the group tees off.
 * @property slots How many players the tee time holds, from 1 to 4.
 * @property players The players occupying slots, in slot order. Never more than [slots].
 */
data class GameTeeTime(
    val time: LocalTime,
    val slots: Int,
    val players: List<GamePlayer>
) {
    /** How many slots are taken. */
    val filled: Int
        get() = players.size

    /** How many slots are still free. */
    val openSlots: Int
        get() = (slots - filled).coerceAtLeast(0)
}

/**
 * An outing an organizer has set up: a course, a date and the tee times booked for it.
 *
 * A game holds a list of tee times so that later work can add more than one. For now every game
 * has exactly one.
 *
 * @property id The game's unique id.
 * @property organizerId The player who created the game.
 * @property course Where the game is played.
 * @property date The day of the game.
 * @property teeTimes The game's tee times, earliest first.
 * @property invitees Everyone invited, in the order the organizer added them. Not capped by the
 *   slot count: inviting more people than there are slots is allowed.
 */
data class Game(
    val id: String,
    val organizerId: String,
    val course: Course,
    val date: LocalDate,
    val teeTimes: List<GameTeeTime>,
    val invitees: List<GameInvitee>
) {
    /** Whether [playerId] organized this game. */
    fun isOrganizer(playerId: String): Boolean = playerId == organizerId

    /** Whether [playerId] holds a slot in any of the game's tee times. */
    fun holdsSlot(playerId: String): Boolean =
        teeTimes.any { teeTime -> teeTime.players.any { it.playerId == playerId } }

    /** The invitee invited by [phone], digits only, or null if nobody was. */
    fun inviteeFor(phone: String): GameInvitee? = invitees.firstOrNull { it.phone == phone }

    /** The game's earliest tee time, the one it is shown and sorted by. Null if it has none. */
    val firstTeeTime: GameTeeTime?
        get() = teeTimes.firstOrNull()

    /** The tee time an invitee joins when they say yes: the game's first. Null if it has none. */
    val joinableTeeTime: GameTeeTime?
        get() = firstTeeTime

    /**
     * Whether confirmed players hold every slot of [joinableTeeTime], or the game has no tee time.
     * A full game takes no more yeses.
     */
    val isFull: Boolean
        get() = joinableTeeTime.let { it == null || it.openSlots == 0 }

    /** The organizer's own slot, or null if they hold none. */
    val organizer: GamePlayer?
        get() = teeTimes.flatMap { it.players }.firstOrNull { it.playerId == organizerId }
}

val previewGamePlayer = GamePlayer(
    playerId = previewPlayer.id,
    name = previewPlayer.name,
    phone = previewPlayer.phone
)

val previewGamePlayerList = previewPlayerList.map { GamePlayer(playerId = it.id, name = it.name, phone = it.phone) }

val previewGameTeeTime = GameTeeTime(
    time = LocalTime(9, 0),
    slots = 4,
    players = listOf(previewGamePlayer)
)

val previewGame = Game(
    id = "previewGame",
    organizerId = previewPlayer.id,
    course = previewCourse,
    date = LocalDate.today.plus(DatePeriod(days = 1)),
    teeTimes = listOf(previewGameTeeTime),
    invitees = emptyList()
)

val previewGameList = listOf(
    previewGame,
    previewGame.copy(
        id = "previewGame2",
        course = previewCourseList[1],
        date = previewGame.date.plus(DatePeriod(days = 3)),
        teeTimes = listOf(previewGameTeeTime.copy(time = LocalTime(8, 10), slots = 2))
    ),
    previewGame.copy(
        id = "previewGame3",
        course = previewCourseList[2],
        date = previewGame.date.plus(DatePeriod(days = 7)),
        teeTimes = listOf(previewGameTeeTime.copy(time = LocalTime(13, 30), slots = 1))
    )
)
