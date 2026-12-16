package net.bradball.teetimecaddie.features.games.extensions

import net.bradbal.teetimecaddie.core.storage.documents.GameDocument
import net.bradball.teetimecaddie.core.extensions.formattedTime
import net.bradball.teetimecaddie.core.extensions.weekdayMonthDay
import net.bradball.teetimecaddie.core.models.Course
import net.bradball.teetimecaddie.core.models.Game
import net.bradball.teetimecaddie.core.models.InviteStatus
import net.bradball.teetimecaddie.core.models.LocalizedText
import net.bradball.teetimecaddie.features.games.GMR
import net.bradball.teetimecaddie.features.games.state.gamesListUiState.GameFillStatus

// `internal` on purpose: `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so a
// document type in any public signature would drag storage types across the iOS framework boundary.

internal fun GameDocument.toModel(): Game = Game(
    id = requireNotNull(id) {
        "GameDocument.id was not populated. Read games through GameStorage, which sets it."
    },
    organizerId = organizerId,
    course = Course(id = courseId, name = courseName),
    date = date,
    teeTimes = teeTimes.map { it.toModel() }.sortedBy { it.time },
    invitees = invitees.entries
        .sortedBy { (_, invitee) -> invitee.order }
        .map { (phone, invitee) -> invitee.toModel(phone) }
)

/** The game's date and first tee time, e.g. "Sat, Jun 13 · 9:00 AM". */
internal fun Game.dateAndTime(): LocalizedText = LocalizedText(
    GMR.strings.games_row_date_time,
    listOf(date.weekdayMonthDay, firstTeeTime?.time?.formattedTime.orEmpty())
)

/** How full this game is: see [GameFillStatus]. */
internal val Game.fillStatus: GameFillStatus
    get() {
        if (isFull) return GameFillStatus.FULL
        val openSlots = joinableTeeTime?.openSlots ?: 0
        val unanswered = invitees.count { it.status == InviteStatus.PENDING }
        return if (unanswered < openSlots) GameFillStatus.OPEN else GameFillStatus.PENDING
    }
