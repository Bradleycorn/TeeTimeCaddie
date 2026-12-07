package net.bradball.teetimecaddie.features.games

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import net.bradbal.teetimecaddie.core.storage.GameStorage
import net.bradbal.teetimecaddie.core.storage.documents.CourseDocument
import net.bradbal.teetimecaddie.core.storage.documents.GameDocument
import net.bradbal.teetimecaddie.core.storage.documents.InviteeAnswerDocument

/**
 * An in-memory [GameStorage] that behaves like the Firestore one: courses are keyed by their
 * normalised name, a publish either writes everything or nothing, and every game comes back with
 * its invitees.
 */
class FakeGameStorage(vararg existingCourses: CourseDocument) : GameStorage {

    val courses: MutableMap<String, CourseDocument> =
        existingCourses.associateBy { it.nameKey }.toMutableMap()

    private val games = MutableStateFlow<List<GameDocument>>(emptyList())

    /** Every game written so far. */
    val writtenGames: List<GameDocument>
        get() = games.value

    /** When set, the next storage call throws it instead of doing anything. */
    var failure: Exception? = null

    /** When set, [publishGame] waits for it to complete before writing anything. */
    var publishGate: CompletableDeferred<Unit>? = null

    /** When set, [invitationsFlow] throws it, while every other call works. */
    var invitationsFailure: Exception? = null

    /** Store [documents] as they are, as if someone else had written them. Each needs an id. */
    fun seed(vararg documents: GameDocument) {
        games.value = games.value + documents
    }

    private var nextId = 1

    override suspend fun publishGame(
        courseKey: String,
        newCourse: CourseDocument,
        buildGame: (CourseDocument) -> GameDocument
    ): GameDocument {
        publishGate?.await()
        failure?.let { throw it }

        val course = courses[courseKey] ?: newCourse
        val game = buildGame(course).also { it.id = "game-${nextId++}" }

        courses[courseKey] = course
        games.value = games.value + game
        return game
    }

    override fun gameFlow(id: String): Flow<GameDocument?> =
        games.map { all ->
            failure?.let { throw it }
            all.firstOrNull { it.id == id }
        }

    override fun gamesFlow(playerId: String, from: LocalDate): Flow<List<GameDocument>> =
        games.map { all ->
            failure?.let { throw it }
            all.filter { playerId in it.playerIds && it.date >= from }.sortedBy { it.date }
        }

    override fun invitationsFlow(phone: String, from: LocalDate): Flow<List<GameDocument>> =
        games.map { all ->
            (failure ?: invitationsFailure)?.let { throw it }
            all.filter { phone in it.invitedPhones && it.date >= from }.sortedBy { it.date }
        }

    override suspend fun answerInvitation(
        id: String,
        phone: String,
        answer: (GameDocument) -> InviteeAnswerDocument?
    ): GameDocument? {
        failure?.let { throw it }
        val game = games.value.firstOrNull { it.id == id } ?: return null

        val write = answer(game) ?: return game
        val updated = game.copy(
            teeTimes = write.seat?.teeTimes ?: game.teeTimes,
            playerIds = write.seat?.playerIds ?: game.playerIds,
            invitees = game.invitees + (phone to write.invitee)
        ).also { it.id = id }
        games.value = games.value.map { if (it.id == id) updated else it }
        return updated
    }
}
