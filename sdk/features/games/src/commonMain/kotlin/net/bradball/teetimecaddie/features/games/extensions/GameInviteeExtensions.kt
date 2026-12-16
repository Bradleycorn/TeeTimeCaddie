package net.bradball.teetimecaddie.features.games.extensions

import net.bradbal.teetimecaddie.core.storage.documents.GameInviteeDocument
import net.bradball.teetimecaddie.core.models.GameInvitee
import net.bradball.teetimecaddie.core.models.InviteStatus

// `internal` on purpose: `:sdk:core:storage` is an implementation-only dependency of `:sdk`, so a
// document type in any public signature would drag storage types across the iOS framework boundary.

// An unrecognised status — written by a newer app version — reads as PENDING rather than failing
// the whole game.
internal fun GameInviteeDocument.toModel(phone: String): GameInvitee = GameInvitee(
    name = name,
    phone = phone,
    playerId = playerId,
    status = InviteStatus.entries.firstOrNull { it.name == status } ?: InviteStatus.PENDING
)

/** @param order Where the invitee falls in the order the organizer added people. */
internal fun GameInvitee.toDocument(order: Int): GameInviteeDocument = GameInviteeDocument(
    name = name,
    playerId = playerId,
    status = status.name,
    order = order
)

/** The invitee documents for these invitees: keyed by phone, each carrying its position. */
internal fun List<GameInvitee>.toInviteesDocument(): Map<String, GameInviteeDocument> =
    mapIndexed { order, invitee -> invitee.phone to invitee.toDocument(order) }.toMap()
