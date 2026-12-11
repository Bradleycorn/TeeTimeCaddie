package net.bradball.teetimecaddie.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import net.bradball.teetimecaddie.core.analytics.AnalyticsEvent
import net.bradball.teetimecaddie.core.analytics.EventPlugin
import net.bradball.teetimecaddie.core.models.Player
import net.bradball.teetimecaddie.core.models.TtcLookup
import net.bradball.teetimecaddie.core.models.TtcResult
import net.bradball.teetimecaddie.core.models.exceptions.TeeTimeCaddieException
import net.bradball.teetimecaddie.features.auth.AuthRepository
import net.bradball.teetimecaddie.features.auth.AuthUser
import net.bradball.teetimecaddie.features.players.PlayerErrors
import net.bradball.teetimecaddie.features.players.PlayerException
import net.bradball.teetimecaddie.features.players.PlayerRepository


/**
 * Hand-written fakes for [SessionManager]'s two collaborators.
 *
 * These are the reason the repositories are interfaces: `SessionManager` touches no Firebase
 * itself, so with these in place its state machine — and in particular the guard that stops
 * [SessionManager.abandonSignUp] deleting a provisioned account — is genuinely testable.
 */
class FakeAuthRepository(
    initialUser: AuthUser? = null
) : AuthRepository {

    private val users = MutableStateFlow(initialUser)

    var signInResult: TtcResult<AuthUser> = TtcResult.Success(AuthUser("user-1", "dana@golf.app"))
    var createAccountResult: TtcResult<AuthUser> = TtcResult.Success(AuthUser("user-1", "dana@golf.app"))
    var deleteSucceeds = true

    var deleteCount = 0
        private set
    var signOutCount = 0
        private set
    val displayNameUpdates = mutableListOf<String>()

    override val currentUser: AuthUser?
        get() = users.value

    override val authChanges: Flow<AuthUser?> = users

    override suspend fun signIn(email: String, password: String): TtcResult<AuthUser> =
        signInResult.also { if (it is TtcResult.Success) users.value = it.data }

    override suspend fun createAccount(email: String, password: String): TtcResult<AuthUser> =
        createAccountResult.also { if (it is TtcResult.Success) users.value = it.data }

    override suspend fun signOut() {
        signOutCount++
        users.value = null
    }

    override suspend fun deleteCurrentUser(): Boolean {
        deleteCount++
        if (deleteSucceeds) users.value = null
        return deleteSucceeds
    }

    var refreshCount = 0
        private set

    /** When true, [refreshAuthentication] signs the user out, as it does when Firebase rejects them. */
    var rejectOnRefresh = false

    override suspend fun refreshAuthentication() {
        refreshCount++
        if (rejectOnRefresh) users.value = null
    }

    override suspend fun updateDisplayName(name: String) {
        displayNameUpdates.add(name)
    }
}

class FakePlayerRepository(
    vararg players: Player
) : PlayerRepository {

    private val store = MutableStateFlow(players.associateBy { it.id })

    /**
     * When false, [playerFlow] emits nothing, as the real one does while the profile can't be read
     * (offline, nothing cached). Setting it back to true delivers the current profile.
     */
    val profileReachable = MutableStateFlow(true)

    /**
     * When set, [playerFlow] fails with it, as the real one does when the profile can't be read at
     * all (permission denied, an undecodable document). Setting it fails any flow already being
     * collected; clear it before the next collection to read the profile again.
     */
    val profileFailure = MutableStateFlow<Throwable?>(null)

    /** When set, every read fails with it — used to prove a failed read is not read as "absent". */
    var readFailure: TeeTimeCaddieException? = null

    /** When set, [createPlayer] fails with it. */
    var createFailure: TeeTimeCaddieException? = null

    /**
     * When set, [createPlayer] waits for it before saving — used to cancel a caller mid-sign-up and
     * prove the work still finishes.
     */
    var createGate: CompletableDeferred<Unit>? = null

    /** How many times [playerFlow] has been collected — used to prove observers share one listener. */
    var playerFlowSubscriptions = 0
        private set

    override fun playerFlow(playerId: String): Flow<Player?> =
        combine(store, profileReachable, profileFailure) { players, reachable, failure ->
            if (failure != null) throw failure
            reachable to players[playerId]
        }
            .filter { (reachable, _) -> reachable }
            .map { (_, player) -> player }
            .onStart { playerFlowSubscriptions++ }

    override suspend fun getPlayer(playerId: String): TtcLookup<Player> =
        readFailure?.let { TtcLookup.Failure(it) } ?: TtcLookup.Success(store.value[playerId])

    override suspend fun findPlayerByPhone(phone: String): TtcLookup<Player> =
        readFailure?.let { TtcLookup.Failure(it) }
            ?: TtcLookup.Success(store.value.values.firstOrNull { it.phone == phone })

    override suspend fun isPhoneInUse(phone: String, excludingPlayerId: String?): TtcResult<Boolean> =
        when (val owner = findPlayerByPhone(phone)) {
            is TtcLookup.Failure -> TtcResult.Failure(owner.error)
            is TtcLookup.Success -> {
                val existing = owner.data
                TtcResult.Success(existing != null && existing.id != excludingPlayerId)
            }
        }

    override suspend fun createPlayer(
        playerId: String,
        name: String,
        email: String,
        phone: String,
        photo: ByteArray?
    ): TtcResult<Player> {
        createGate?.await()
        createFailure?.let { return TtcResult.Failure(it) }
        val player = Player(id = playerId, name = name, email = email, phone = phone)
        store.value = store.value + (playerId to player)
        return TtcResult.Success(player)
    }

    override suspend fun updatePlayer(player: Player): TtcResult<Player> {
        store.value = store.value + (player.id to player)
        return TtcResult.Success(player)
    }
}

/** Records every analytics event it receives, in order. */
class RecordingEventPlugin : EventPlugin {
    /** The events received. */
    val received = mutableListOf<AnalyticsEvent>()

    /** The names of the events received. */
    val events: List<String> get() = received.map { it.name }

    override fun logEvent(event: AnalyticsEvent): Boolean {
        received.add(event)
        return true
    }

    override fun setUserId(userId: String) = Unit
}

/**
 * A read that genuinely failed — as opposed to one that succeeded and found nothing. Used to prove
 * the two are never conflated.
 */
fun readFailure() = PlayerException(PlayerErrors.LOAD_FAILED)

/** Convenience for building a phone collision in tests. */
fun phoneInUseFailure() = PlayerException(PlayerErrors.PHONE_IN_USE)
