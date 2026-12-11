package net.bradball.teetimecaddie.android.feature.games

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import net.bradball.teetimecaddie.core.models.Course
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.GameInvitee
import net.bradball.teetimecaddie.core.models.GamePlayer
import net.bradball.teetimecaddie.core.models.GameTeeTime
import net.bradball.teetimecaddie.core.models.InviteStatus
import net.bradball.teetimecaddie.core.models.NewInvitee
import net.bradball.teetimecaddie.core.models.Player
import net.bradball.teetimecaddie.core.models.TtcResult
import net.bradball.teetimecaddie.features.games.GameErrors
import net.bradball.teetimecaddie.features.games.GameException
import net.bradball.teetimecaddie.features.games.GamesRepository

/**
 * A hand-written [GamesRepository] for ViewModel tests.
 *
 * It does not reproduce the SDK's rules (those are tested in the SDK); it records what it was
 * asked and answers with whatever the test configured.
 */
class FakeGamesRepository(vararg games: Game) : GamesRepository {

    private val games = MutableStateFlow(games.toList())

    /** Each publish request, in order. */
    val publishRequests = mutableListOf<PublishRequest>()

    /** When set, [publishGame] fails with this instead of publishing. */
    var publishFailure: GameErrors? = null

    /** When set, [publishGame] waits for this before answering, so a test can see it in flight. */
    var publishGate: CompletableDeferred<Unit>? = null

    /** The stored spelling a published course comes back with. Defaults to the name as typed. */
    var storedCourseName: ((String) -> String) = { it.trim() }

    data class PublishRequest(
        val organizer: Player,
        val courseName: String,
        val date: LocalDate,
        val time: LocalTime,
        val slots: Int,
        val invitees: List<NewInvitee> = emptyList(),
    )

    fun setGames(vararg updated: Game) {
        games.value = updated.toList()
    }

    override suspend fun publishGame(
        organizer: Player,
        courseName: String,
        date: LocalDate,
        time: LocalTime,
        slots: Int,
        invitees: List<NewInvitee>,
    ): TtcResult<Game> {
        publishRequests += PublishRequest(organizer, courseName, date, time, slots, invitees)
        publishGate?.await()
        publishFailure?.let { return TtcResult.Failure(GameException(it)) }

        val name = storedCourseName(courseName)
        val game = Game(
            id = "game-${publishRequests.size}",
            organizerId = organizer.id,
            course = Course(id = name.lowercase(), name = name),
            date = date,
            teeTimes = listOf(
                GameTeeTime(time, slots, listOf(GamePlayer(organizer.id, organizer.name, organizer.phone)))
            ),
            invitees = invitees.map {
                GameInvitee(it.name, it.phone, playerId = null, status = InviteStatus.PENDING)
            },
        )
        games.value = games.value + game
        return TtcResult.Success(game)
    }

    /**
     * When set, [observeGames] emits this failure and ends, as the SDK does when the games can't be
     * read. Read as each subscription starts, so a test can clear it before a retry.
     */
    var gamesFailure: GameErrors? = null

    /** How many times [observeGames] has been collected. */
    var gamesSubscriptions = 0
        private set

    override fun observeGames(player: Player): Flow<TtcResult<List<Game>>> = flow {
        gamesSubscriptions++
        gamesFailure?.let {
            emit(TtcResult.Failure(GameException(it)))
            return@flow
        }
        emitAll(games.map { all ->
            TtcResult.Success(all.filter { it.holdsSlot(player.id) || it.inviteeFor(player.phone) != null })
        })
    }

    /** Each game id [observeGame] was asked for, in order. */
    val observedGameIds = mutableListOf<String>()

    override fun observeGame(gameId: String): Flow<TtcResult<Game>> = also { observedGameIds += gameId }.games.map { all ->
        all.firstOrNull { it.id == gameId }
            ?.let { TtcResult.Success(it) }
            ?: TtcResult.Failure(GameException(GameErrors.NOT_FOUND))
    }

    /** Each answer, in order: the game's id and whether it was a yes. */
    val respondRequests = mutableListOf<Pair<String, Boolean>>()

    /** When set, [respondToInvite] fails with this instead of answering. */
    var respondFailure: GameErrors? = null

    /** When set, [respondToInvite] waits for this before answering, so a test can see it in flight. */
    var respondGate: CompletableDeferred<Unit>? = null

    override suspend fun respondToInvite(gameId: String, player: Player, accept: Boolean): TtcResult<Game> {
        respondRequests += gameId to accept
        respondGate?.await()
        respondFailure?.let { return TtcResult.Failure(GameException(it)) }
        return games.value.firstOrNull { it.id == gameId }
            ?.let { TtcResult.Success(it) }
            ?: TtcResult.Failure(GameException(GameErrors.NOT_FOUND))
    }

    /** Each answer the organizer recorded, in order: the game's id, the invitee's number and whether it was a yes. */
    val recordRequests = mutableListOf<Triple<String, String, Boolean>>()

    /** When set, [recordResponse] fails with this instead of recording. */
    var recordFailure: GameErrors? = null

    /** When set, [recordResponse] waits for this before answering, so a test can see it in flight. */
    var recordGate: CompletableDeferred<Unit>? = null

    override suspend fun recordResponse(
        gameId: String,
        organizer: Player,
        inviteePhone: String,
        accept: Boolean,
    ): TtcResult<Game> {
        recordRequests += Triple(gameId, inviteePhone, accept)
        recordGate?.await()
        recordFailure?.let { return TtcResult.Failure(GameException(it)) }
        return games.value.firstOrNull { it.id == gameId }
            ?.let { TtcResult.Success(it) }
            ?: TtcResult.Failure(GameException(GameErrors.NOT_FOUND))
    }
}
