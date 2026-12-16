package net.bradball.teetimecaddie.features.games.extensions

import net.bradball.teetimecaddie.core.extensions.isValidPhoneNumber
import net.bradball.teetimecaddie.core.models.NewInvitee
import net.bradball.teetimecaddie.features.games.ContactsRepository
import net.bradball.teetimecaddie.features.games.DeviceContact

/**
 * The contacts as people to invite, sorted by name ignoring case: see
 * [ContactsRepository.choosePickedContacts]. Names and numbers lose surrounding spaces; numbers
 * otherwise keep the form they were written in, for display.
 */
internal fun List<DeviceContact>.toNewInvitees(): List<NewInvitee> =
    mapNotNull { contact ->
        val name = contact.name.trim()
        if (name.isEmpty()) return@mapNotNull null
        val usable = contact.phones.filter { it.number.isValidPhoneNumber }
        val phone = usable.firstOrNull { it.isMobile } ?: usable.firstOrNull() ?: return@mapNotNull null
        NewInvitee(name = name, phone = phone.number.trim())
    }.sortedBy { it.name.lowercase() }
