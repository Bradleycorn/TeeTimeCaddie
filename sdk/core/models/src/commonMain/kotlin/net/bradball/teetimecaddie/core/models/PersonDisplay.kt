package net.bradball.teetimecaddie.core.models

import net.bradball.teetimecaddie.core.extensions.PHONE_NUMBER_LENGTH
import net.bradball.teetimecaddie.core.extensions.formattedPhoneNumber
import net.bradball.teetimecaddie.core.extensions.toPhoneDigits

// How a person is shown, shared by every model that describes one, so the same person looks the
// same in each of them.

/** The single uppercase letter shown in the avatar of someone named [name]. */
internal fun avatarInitial(name: String): String = name.trim().take(1).uppercase()

/** Just the first name of someone named [name]: "Matt" from "Matt Chen". */
internal fun firstName(name: String): String = name.trim().substringBefore(' ')

/**
 * [phone] for display: formatted like `"(415) 555-0188"` when it is a 10-digit number, and as it
 * was given otherwise. Formatting keeps only 10 digits, so it would garble a longer international
 * number.
 */
internal fun displayPhone(phone: String): String =
    if (phone.toPhoneDigits().length == PHONE_NUMBER_LENGTH) {
        phone.formattedPhoneNumber
    } else {
        phone.trim()
    }
