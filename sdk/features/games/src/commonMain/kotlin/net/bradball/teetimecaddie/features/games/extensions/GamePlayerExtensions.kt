package net.bradball.teetimecaddie.features.games.extensions

import net.bradbal.teetimecaddie.core.storage.documents.GamePlayerDocument
import net.bradball.teetimecaddie.core.models.AvatarTone
import net.bradball.teetimecaddie.core.models.GamePlayer

// `internal` on purpose: `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so a
// document type in any public signature would drag storage types across the iOS framework boundary.

internal fun GamePlayerDocument.toModel(): GamePlayer =
    GamePlayer(playerId = playerId, name = name, phone = phone)

internal fun GamePlayer.toDocument(): GamePlayerDocument =
    GamePlayerDocument(playerId = playerId, name = name, phone = phone)

/**
 * This player's avatar color in a game [organizerId] organized: gold for the organizer, otherwise
 * the player's own color from their name.
 */
internal fun GamePlayer.avatarTone(organizerId: String): AvatarTone =
    if (playerId == organizerId) AvatarTone.SECONDARY else AvatarTone.forName(name)
