package net.bradball.teetimecaddie.features.games.state.gamesListUiState

import net.bradball.teetimecaddie.core.extensions.formattedTime
import net.bradball.teetimecaddie.core.extensions.weekdayMonthDay
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.LocalizedText
import net.bradball.teetimecaddie.features.games.GMR
import net.bradball.teetimecaddie.features.games.firstTeeTime

/** The game's date and first tee time, e.g. "Sat, Jun 13 · 9:00 AM". */
internal fun Game.dateAndTime(): LocalizedText = LocalizedText(
    GMR.strings.games_row_date_time,
    listOf(date.weekdayMonthDay, firstTeeTime?.time?.formattedTime.orEmpty())
)
