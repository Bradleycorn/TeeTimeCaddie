package net.bradball.teetimecaddie.features.games.state.gamesListUiState

import net.bradball.teetimecaddie.core.extensions.toPhoneDigits
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.InviteStatus
import net.bradball.teetimecaddie.core.models.LocalizedText
import net.bradball.teetimecaddie.core.models.Player
import net.bradball.teetimecaddie.core.models.TtcResult
import net.bradball.teetimecaddie.features.games.GMR

/**
 * State for the Games tab.
 *
 * A sealed hierarchy rather than a data class, because the cases never occur together: the tab
 * shows a spinner, an error, the empty state, or the list.
 */
sealed interface GamesListUiState {
    data object Loading : GamesListUiState
    data object Empty : GamesListUiState

    /** The games couldn't be read before any had loaded. Offers to try again. */
    data object Error : GamesListUiState {
        val title: LocalizedText
            get() = LocalizedText(GMR.strings.games_load_failed_title)

        val message: LocalizedText
            get() = LocalizedText(GMR.strings.games_load_failed_message)
    }

    /**
     * @property games The upcoming games, earliest first: those the player holds a slot in, and
     *   those they were invited to and said yes to.
     * @property invites The invitations still waiting for the player's answer, earliest first.
     *   Shown together in one card above [games].
     */
    data class Content(
        val games: List<GameRowUiState>,
        val invites: List<InviteRowUiState> = emptyList()
    ) : GamesListUiState {
        /** The invite card's header: "New invite", or "3 new invites". */
        val invitesHeader: LocalizedText
            get() = if (invites.size == 1) {
                LocalizedText(GMR.strings.games_invites_header_one)
            } else {
                LocalizedText(GMR.strings.games_invites_header_many, listOf(invites.size.toString()))
            }

        /** Whether to show the "Upcoming games" header. Hidden when only invitations are listed. */
        val showsUpcomingHeader: Boolean
            get() = games.isNotEmpty()
    }
}

/**
 * What the Games tab shows after [result] arrives, given that it shows this state now.
 *
 * Games that were read replace whatever was shown, as [toGamesListUiState] maps them. A failure
 * shows [GamesListUiState.Error] only while nothing has loaded yet; once the list or the empty
 * state has been shown, it stays, so the player keeps the last games that were read.
 */
fun GamesListUiState.updatedWith(result: TtcResult<List<Game>>, viewer: Player): GamesListUiState =
    when (result) {
        is TtcResult.Success -> result.data.toGamesListUiState(viewer)
        is TtcResult.Failure -> when (this) {
            GamesListUiState.Loading, GamesListUiState.Error -> GamesListUiState.Error
            GamesListUiState.Empty, is GamesListUiState.Content -> this
        }
    }

/**
 * What the Games tab shows for these games, as [viewer] sees them: the empty state, or the
 * invitations still waiting for their answer and a row for every other game.
 *
 * An invitation is waiting when [viewer]'s number was invited and hasn't answered yet. A game
 * they declined isn't listed at all, unless they hold a slot in it; with nothing else to list,
 * the tab shows its empty state.
 */
fun List<Game>.toGamesListUiState(viewer: Player): GamesListUiState {
    val phone = viewer.phone.toPhoneDigits()
    val listed = filterNot { game ->
        game.inviteeFor(phone)?.status == InviteStatus.DECLINED && !game.holdsSlot(viewer.id)
    }
    if (listed.isEmpty()) return GamesListUiState.Empty

    val (waiting, others) = listed.partition { game ->
        game.inviteeFor(phone)?.status == InviteStatus.PENDING && !game.holdsSlot(viewer.id)
    }
    return GamesListUiState.Content(
        games = others.map { it.toRowUiState() },
        invites = waiting.map { it.toInviteRowUiState() }
    )
}
