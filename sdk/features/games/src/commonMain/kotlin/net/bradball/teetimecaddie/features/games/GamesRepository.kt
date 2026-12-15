package net.bradball.teetimecaddie.features.games

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import net.bradbal.teetimecaddie.core.storage.GameStorage
import net.bradbal.teetimecaddie.core.storage.documents.CourseDocument
import net.bradbal.teetimecaddie.core.storage.documents.GameDocument
import net.bradball.teetimecaddie.core.analytics.AnalyticsEvent
import net.bradball.teetimecaddie.core.analytics.EventManager
import net.bradball.teetimecaddie.core.analytics.LoggableExceptionTypes
import net.bradball.teetimecaddie.core.extensions.cleanName
import net.bradball.teetimecaddie.core.extensions.isValidPhoneNumber
import net.bradball.teetimecaddie.core.extensions.toPhoneDigits
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.GameInvitee
import net.bradball.teetimecaddie.core.models.GamePlayer
import net.bradball.teetimecaddie.core.models.GameTeeTime
import net.bradball.teetimecaddie.core.models.InviteStatus
import net.bradball.teetimecaddie.core.models.NewInvitee
import net.bradball.teetimecaddie.core.models.Player
import net.bradball.teetimecaddie.core.models.TtcLookup
import net.bradball.teetimecaddie.core.models.TtcResult
import net.bradball.teetimecaddie.features.games.extensions.courseKey
import net.bradball.teetimecaddie.features.games.extensions.toDocument
import net.bradball.teetimecaddie.features.games.extensions.toInviteesDocument
import net.bradball.teetimecaddie.features.games.extensions.toModel

/**
 * Games: publishing them, reading them back, and recording answers to their invitations.
 *
 * Takes players as parameters. Who is signed in is `SessionManager`'s concern.
 *
 * **Nothing here throws.** Failures come back as [TtcResult.Failure] carrying a [GameException].
 */
interface GamesRepository {

    /**
     * Publishes a new game with a single tee time, and invites people to it.
     *
     * The course is matched by name, ignoring case and extra spaces: a name matching an existing
     * course reuses it, keeping that course's stored spelling, and any other name records a new
     * course. The organizer automatically takes the tee time's first slot.
     *
     * Each invitee's number is normalized and matched against players' numbers: a match is
     * recorded as an app-user invitee, anyone else as an invitee the organizer manages. The
     * caller never says which is which. A number listed twice is invited once, under the first
     * name it came with, and the organizer's own number is skipped — they are already playing.
     *
     * Once called, the publish runs to completion even if the caller is cancelled: only the wait
     * for the result is abandoned, so leaving a screen mid-publish never leaves it unknown whether
     * the game was created.
     *
     * @param organizer The player publishing the game, who becomes its organizer.
     * @param courseName The course's name, as entered. Leading and trailing spaces are ignored.
     * @param date The day the game is played.
     * @param time The tee time's start time.
     * @param slots How many players the tee time holds, from 1 to 4.
     * @param invitees The people to invite, in the order they were added. May outnumber the slots.
     * @return The published game, carrying the stored course spelling. [GameErrors.NO_COURSE] for
     *   a blank course, [GameErrors.INVALID_SLOTS] for an out-of-range slot count and
     *   [GameErrors.INVALID_INVITEE] for an invitee without a name or a complete US phone number,
     *   all reported without writing anything.
     */
    suspend fun publishGame(
        organizer: Player,
        courseName: String,
        date: LocalDate,
        time: LocalTime,
        slots: Int,
        invitees: List<NewInvitee>
    ): TtcResult<Game>

    /**
     * Observes every game [player] is part of from today on: the ones they're playing in, and the
     * ones they've been invited to, whether or not they've answered yet.
     *
     * Emits again whenever one of those games changes, or the player is invited to another. At
     * midnight, "today" moves on, and the day's games drop out.
     *
     * @param player The player whose games to list.
     * @return The player's games, earliest first, each listed once. A read failure emits
     *   [GameErrors.LOAD_FAILED] and ends the flow. If only the invitations can't be read, the
     *   games [player] holds a slot in still come through.
     */
    fun observeGames(player: Player): Flow<TtcResult<List<Game>>>

    /**
     * Observes one game, emitting it again whenever it changes — when someone answers, say.
     *
     * @param gameId The id of the game to observe.
     * @return The game. [GameErrors.NOT_FOUND] while no game has [gameId]. A read failure emits
     *   [GameErrors.LOAD_FAILED] and ends the flow.
     */
    fun observeGame(gameId: String): Flow<TtcResult<Game>>

    /**
     * Records [player]'s own answer to their invitation to a game: yes or no.
     *
     * The invitation is matched by [player]'s phone number. A yes takes the tee time's next free
     * slot. The answer is read and written in one transaction, so two invitees racing for the
     * last slot can't both get it. For an organizer answering on an invitee's behalf, use
     * [recordResponse].
     *
     * @param gameId The id of the game [player] was invited to.
     * @param player The invited player answering for themselves.
     * @param accept True for yes, false for no.
     * @return The game as it stands after the answer. An invitation already answered, perhaps
     *   from another device, isn't changed and returns the game as it is.
     *   [GameErrors.GAME_FULL] for a yes once every slot is taken, which leaves the invitation
     *   pending. [GameErrors.NOT_FOUND] when no game has [gameId] or [player] wasn't invited to
     *   it. [GameErrors.RESPOND_FAILED] when the write fails.
     */
    suspend fun respondToInvite(gameId: String, player: Player, accept: Boolean): TtcResult<Game>

    /**
     * Records an answer, yes or no, on behalf of an invitee who hasn't answered, by the game's
     * organizer. The invitee may or may not use the app.
     *
     * A yes takes the tee time's next free slot under the name they were invited by. The slot is
     * linked to their account only when the account the game named for them at publish still owns
     * [inviteePhone]; an invitee without the app holds a slot with no account. Like an invitee's own
     * answer ([respondToInvite]), it is read and written in one transaction, so the organizer and
     * an invitee racing for the last slot can't both get it.
     *
     * @param gameId The id of the game the invitee was invited to.
     * @param organizer The player recording the answer, who must have organized the game.
     * @param inviteePhone The number the invitee was invited by. Formatting is ignored.
     * @param accept True for yes, false for no.
     * @return The game as it stands after the answer. An invitation already answered, by the
     *   invitee or from another device, isn't changed and returns the game as it is.
     *   [GameErrors.GAME_FULL] for a yes once every slot is taken, which leaves the invitation
     *   pending. [GameErrors.NOT_FOUND] when no game has [gameId], [organizer] didn't organize it,
     *   or nobody was invited by [inviteePhone]. [GameErrors.RESPOND_FAILED] when the write fails.
     */
    suspend fun recordResponse(
        gameId: String,
        organizer: Player,
        inviteePhone: String,
        accept: Boolean
    ): TtcResult<Game>
}

/** The most players a tee time can hold. */
const val MAX_TEE_TIME_SLOTS = 4

/**
 * The [GamesRepository] the apps use. It also logs:
 * - [AnalyticsEvent.PublishGame] each time a game is published.
 * - [AnalyticsEvent.AnswerInvite] each time an answer is written, by the invitee or the organizer.
 *
 * @param externalScope A scope that outlives every caller. [publishGame] runs its work there and
 *   awaits it, so a cancelled caller cannot cut a publish short.
 * @param dates Today's date, and each new one as midnight passes. [observeGames] lists games from
 *   the latest one on.
 * @param findPlayerByPhone Looks up the player who owns a phone number, as
 *   `PlayerRepository.findPlayerByPhone` does. A function rather than the repository so this
 *   module does not depend on another feature module.
 * @param signedInPlayerId The id of the player signed in now, or null. Used only to tell an
 *   expected failure from one worth logging: Firestore can report a listener's permission error
 *   before a sign-out reaches the flow, so [observeGames] logs a failure only while its player is
 *   still signed in.
 */
class GamesRepositoryImpl(
    private val eventManager: EventManager,
    private val gameStorage: GameStorage,
    private val externalScope: CoroutineScope,
    private val dates: Flow<LocalDate> = localDates(),
    private val signedInPlayerId: () -> String?,
    private val findPlayerByPhone: suspend (phone: String) -> TtcLookup<Player>
) : GamesRepository {

    override suspend fun publishGame(
        organizer: Player,
        courseName: String,
        date: LocalDate,
        time: LocalTime,
        slots: Int,
        invitees: List<NewInvitee>
    ): TtcResult<Game> = externalScope.async {
        performPublishGame(organizer, courseName, date, time, slots, invitees)
    }.await()

    private suspend fun performPublishGame(
        organizer: Player,
        courseName: String,
        date: LocalDate,
        time: LocalTime,
        slots: Int,
        invitees: List<NewInvitee>
    ): TtcResult<Game> {
        if (courseName.isBlank()) return TtcResult.Failure(GameException(GameErrors.NO_COURSE))
        if (slots !in 1..MAX_TEE_TIME_SLOTS) {
            return TtcResult.Failure(GameException(GameErrors.INVALID_SLOTS))
        }
        val cleanInvitees = invitees.map { it.name.trim() to it.phone.toPhoneDigits() }
        if (cleanInvitees.any { (name, phone) -> name.isEmpty() || !phone.isValidPhoneNumber }) {
            return TtcResult.Failure(GameException(GameErrors.INVALID_INVITEE))
        }
        val gameInvitees = when (val classified = classify(organizer, cleanInvitees)) {
            is TtcResult.Success -> classified.data
            is TtcResult.Failure -> return classified
        }

        val key = courseKey(courseName)
        val newCourse = CourseDocument(name = courseName.cleanName(), nameKey = key)
        val teeTime = GameTeeTime(
            time = time,
            slots = slots,
            players = listOf(
                GamePlayer(playerId = organizer.id, name = organizer.name, phone = organizer.phone.toPhoneDigits())
            )
        )

        return tryStorage("publish_game", GameErrors.PUBLISH_FAILED) {
            val game = gameStorage.publishGame(key, newCourse) { course ->
                GameDocument(
                    organizerId = organizer.id,
                    courseId = course.nameKey,
                    courseName = course.name,
                    date = date,
                    teeTimes = listOf(teeTime.toDocument()),
                    playerIds = listOf(organizer.id),
                    invitees = gameInvitees.toInviteesDocument(),
                    invitedPhones = gameInvitees.map { it.phone }
                )
            }
            TtcResult.Success(game.toModel())
        }.also {
            if (it is TtcResult.Success) eventManager.logEvent(AnalyticsEvent.PublishGame(slots))
        }
    }

    // Invitations are found by the player's phone number, not by the player id on an invitee, so
    // an account created after a game was published still finds its invitation. A player who said
    // yes is in both queries, hence the distinctBy. If only the invitations can't be read — the
    // index missing, say — that is logged and the player's other games still come through.
    //
    // Failures for a player who has already signed out are expected and not logged; see
    // signedInPlayerId.
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeGames(player: Player): Flow<TtcResult<List<Game>>> = dates
        .flatMapLatest { today ->
            val invitations = gameStorage.invitationsFlow(player.phone.toPhoneDigits(), today).catch { ex ->
                logGamesFailure(player, ex, "invitations")
                emit(emptyList())
            }

            combine(gameStorage.gamesFlow(player.id, today), invitations) { playing, invited ->
                (playing + invited)
                    .distinctBy { it.id }
                    .map { it.toModel() }
                    .sortedWith(compareBy({ it.date }, { it.firstTeeTime?.time }))
            }
        }
        .map<_, TtcResult<List<Game>>> { TtcResult.Success(it) }
        .catch { ex ->
            logGamesFailure(player, ex, "observe_games")
            emit(TtcResult.Failure(GameException(GameErrors.LOAD_FAILED, cause = ex as? Exception)))
        }

    private fun logGamesFailure(player: Player, ex: Throwable, action: String) {
        if (signedInPlayerId() == player.id) {
            eventManager.logException(ex, LoggableExceptionTypes.GAMES, hashMapOf("action" to action))
        }
    }

    override fun observeGame(gameId: String): Flow<TtcResult<Game>> =
        gameStorage.gameFlow(gameId)
            .map<_, TtcResult<Game>> { document ->
                if (document == null) {
                    TtcResult.Failure(GameException(GameErrors.NOT_FOUND))
                } else {
                    TtcResult.Success(document.toModel())
                }
            }
            .catch { ex ->
                eventManager.logException(
                    ex, LoggableExceptionTypes.GAMES, hashMapOf("action" to "observe_game")
                )
                emit(TtcResult.Failure(GameException(GameErrors.LOAD_FAILED, cause = ex as? Exception)))
            }

    override suspend fun respondToInvite(
        gameId: String,
        player: Player,
        accept: Boolean
    ): TtcResult<Game> {
        val phone = player.phone.toPhoneDigits()
        return saveAnswer(gameId, phone, accept, "answer_invite", AnalyticsEvent.AnswerInvite.Source.PLAYER) {
            it.answer(phone, player, accept)
        }
    }

    override suspend fun recordResponse(
        gameId: String,
        organizer: Player,
        inviteePhone: String,
        accept: Boolean
    ): TtcResult<Game> {
        val phone = inviteePhone.toPhoneDigits()
        // Who owns the number now decides whether a yes seats the invitee under their account. Read
        // before the transaction, which cannot run queries. Only a yes needs it.
        val numberOwnerId = if (accept) {
            when (val owner = findPlayerByPhone(phone)) {
                is TtcLookup.Success -> owner.data?.id
                is TtcLookup.Failure -> return TtcResult.Failure(
                    GameException(GameErrors.RESPOND_FAILED, cause = owner.error as? Exception)
                )
            }
        } else {
            null
        }
        return saveAnswer(gameId, phone, accept, "record_response", AnalyticsEvent.AnswerInvite.Source.ORGANIZER) {
            it.recordAnswer(organizer.id, phone, numberOwnerId, accept)
        }
    }

    /**
     * Save an answer to the invitation [phone] received to a game, in one transaction, and log it.
     *
     * Shared by an invitee's own answer and the organizer's answer for them: they differ only in
     * whose number answers and in [decide], which works out the answer from the game as read.
     *
     * @param action Names the storage call when a failure is logged.
     * @param source Who answered, for the `answer_invite` event logged when an answer is written.
     * @param decide Builds the answer from the game as read. It can run more than once, as the
     *   transaction retries, so it must only compute.
     * @return The game as it stands after the answer. [GameErrors.NOT_FOUND] for a missing game, an
     *   uninvited number or someone who isn't the organizer answering for an invitee,
     *   [GameErrors.GAME_FULL] for a yes once every slot is taken, and
     *   [GameErrors.RESPOND_FAILED] when the write fails.
     */
    private suspend fun saveAnswer(
        gameId: String,
        phone: String,
        accept: Boolean,
        action: String,
        source: AnalyticsEvent.AnswerInvite.Source,
        decide: (GameDocument) -> InviteAnswer
    ): TtcResult<Game> {
        // The transaction may run its change more than once; the last run's answer is the one
        // that was written.
        var answer: InviteAnswer? = null

        return tryStorage(action, GameErrors.RESPOND_FAILED) {
            val game = gameStorage.answerInvitation(gameId, phone) { document ->
                decide(document)
                    .also { answer = it }
                    .let { (it as? InviteAnswer.Write)?.answer }
            }
            when {
                game == null || answer == InviteAnswer.NotInvited || answer == InviteAnswer.NotOrganizer ->
                    TtcResult.Failure(GameException(GameErrors.NOT_FOUND))
                answer == InviteAnswer.Full -> TtcResult.Failure(GameException(GameErrors.GAME_FULL))
                else -> TtcResult.Success(game.toModel())
            }
        }.also {
            if (it is TtcResult.Success && answer is InviteAnswer.Write) {
                eventManager.logEvent(AnalyticsEvent.AnswerInvite(accept, source))
            }
        }
    }

    /**
     * Turn the cleaned invitees into [GameInvitee]s, recording which numbers belong to a player.
     *
     * One lookup per number: the `players` rules allow only single-result queries. Done before the
     * publish transaction, which cannot run queries. A failed lookup fails the publish rather
     * than recording an app user as someone the organizer manages.
     */
    private suspend fun classify(
        organizer: Player,
        invitees: List<Pair<String, String>>
    ): TtcResult<List<GameInvitee>> {
        val unique = invitees
            .distinctBy { (_, phone) -> phone }
            .filter { (_, phone) -> phone != organizer.phone.toPhoneDigits() }

        return TtcResult.Success(
            unique.map { (name, phone) ->
                val playerId = when (val match = findPlayerByPhone(phone)) {
                    is TtcLookup.Success -> match.data?.id
                    is TtcLookup.Failure -> return TtcResult.Failure(
                        GameException(GameErrors.PUBLISH_FAILED, cause = match.error as? Exception)
                    )
                }
                GameInvitee(name = name, phone = phone, playerId = playerId, status = InviteStatus.PENDING)
            }
        )
    }

    /**
     * Run a storage call, turning anything it throws into a [failure] result. [block] reports its
     * own outcomes, such as a read that found nothing.
     *
     * The storage layer still throws — it wraps Firestore — so this is the boundary where those
     * exceptions stop and become values.
     */
    private suspend inline fun <T : Any> tryStorage(
        action: String,
        failure: GameErrors,
        block: () -> TtcResult<T>
    ): TtcResult<T> = try {
        block()
    } catch (ex: Exception) {
        // Re-throws if this coroutine was cancelled, so cancellation is not swallowed into a
        // Failure. See the note in AuthRepository for why this beats catching the type.
        currentCoroutineContext().ensureActive()
        eventManager.logException(ex, LoggableExceptionTypes.GAMES, hashMapOf("action" to action))
        TtcResult.Failure(GameException(failure, cause = ex))
    }
}
