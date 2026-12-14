package net.bradball.teetimecaddie.features.games

import net.bradbal.teetimecaddie.core.storage.documents.GameDocument
import net.bradbal.teetimecaddie.core.storage.documents.GameTeeTimeDocument
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.GameTeeTime

/** The game's earliest tee time, the one it is shown and sorted by. Null if it has none. */
internal val Game.firstTeeTime: GameTeeTime?
    get() = teeTimes.firstOrNull()

/** The tee time an invitee joins when they say yes: the game's first. Null if it has none. */
internal val Game.joinableTeeTime: GameTeeTime?
    get() = firstTeeTime

/** The stored game's tee time an invitee joins when they say yes, as [Game.joinableTeeTime]. */
internal val GameDocument.joinableTeeTime: GameTeeTimeDocument?
    get() = teeTimes.firstOrNull()
