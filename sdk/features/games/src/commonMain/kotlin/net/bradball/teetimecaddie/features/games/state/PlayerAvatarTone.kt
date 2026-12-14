package net.bradball.teetimecaddie.features.games.state

import net.bradball.teetimecaddie.core.models.AvatarTone
import net.bradball.teetimecaddie.core.models.GamePlayer

/**
 * This player's avatar color in a game [organizerId] organized: gold for the organizer, otherwise
 * the player's own color from their name.
 */
internal fun GamePlayer.avatarTone(organizerId: String): AvatarTone =
    if (playerId == organizerId) AvatarTone.SECONDARY else AvatarTone.forName(name)
