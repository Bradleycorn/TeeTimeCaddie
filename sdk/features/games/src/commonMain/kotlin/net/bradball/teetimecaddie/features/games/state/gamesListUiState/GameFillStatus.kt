package net.bradball.teetimecaddie.features.games.state.gamesListUiState

import net.bradball.teetimecaddie.core.models.LocalizedText
import net.bradball.teetimecaddie.features.games.GMR

/** How full a game is, as its Games-tab row's chip shows it. */
enum class GameFillStatus {
    /** At least one slot is held by neither a confirmed player nor an invitee who hasn't answered. Labelled "Open". */
    OPEN,

    /** Every free slot could go to an invitee who hasn't answered yet. Labelled "Pending". */
    PENDING,

    /**
     * Confirmed players hold every slot. Labelled "Full", even while some invitees haven't
     * answered: there's no slot left for them.
     */
    FULL;

    /** The chip's text: "Open", "Pending" or "Full". */
    val label: LocalizedText
        get() = LocalizedText(
            when (this) {
                OPEN -> GMR.strings.games_status_open
                PENDING -> GMR.strings.games_status_pending
                FULL -> GMR.strings.games_status_full
            }
        )
}
