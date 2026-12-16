package net.bradball.teetimecaddie.features.games.extensions

import net.bradbal.teetimecaddie.core.storage.documents.GameTeeTimeDocument
import net.bradball.teetimecaddie.core.models.GameTeeTime

// `internal` on purpose: `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so a
// document type in any public signature would drag storage types across the iOS framework boundary.

internal fun GameTeeTimeDocument.toModel(): GameTeeTime = GameTeeTime(
    time = time,
    slots = slots,
    players = players.map { it.toModel() }
)

internal fun GameTeeTime.toDocument(): GameTeeTimeDocument = GameTeeTimeDocument(
    time = time,
    slots = slots,
    players = players.map { it.toDocument() }
)
