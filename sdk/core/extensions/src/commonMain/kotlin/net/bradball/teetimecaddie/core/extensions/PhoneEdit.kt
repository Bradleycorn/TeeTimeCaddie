package net.bradball.teetimecaddie.core.extensions

/**
 * A phone number after an edit: the formatted [text], and the [cursor] position in it as a
 * UTF-16 offset.
 */
data class PhoneEdit(val text: String, val cursor: Int)

/**
 * Formats a phone number as it is being edited and works out where the cursor goes.
 *
 * [edited] is the text after the edit, [cursor] the cursor position in it (a UTF-16 offset), and
 * [previous] the text before the edit. The result is [edited] formatted with [formattedPhoneNumber],
 * with the cursor kept right after the same digit it followed in [edited]. Formatting adds and
 * moves separators, so without this the cursor would end up somewhere else.
 *
 * An edit that removed only separators, such as backspace just after the dash, deletes the digit
 * before the cursor instead. Otherwise the formatter would put the separator straight back and the
 * backspace would do nothing.
 *
 * The number follows the same rules as [toPhoneDigits] and [formattedPhoneNumber]: a leading
 * country code is dropped at 11 digits, and digits beyond [PHONE_NUMBER_LENGTH] are dropped from
 * the end.
 *
 * ```
 * formatPhoneEdit("(502) 555-1234", "(502) 55-1234", cursor = 8)  == PhoneEdit("(502) 551-234", 8)
 * formatPhoneEdit("(502) 555-1234", "(502) 5551234", cursor = 9)  == PhoneEdit("(502) 551-234", 8)
 * ```
 */
fun formatPhoneEdit(previous: String, edited: String, cursor: Int): PhoneEdit {
    var digits = edited.digitsOnly
    var digitsBeforeCursor = edited.take(cursor.coerceIn(0, edited.length)).count { it.isDigit() }

    val removedOnlySeparators = edited.length < previous.length && digits == previous.digitsOnly
    if (removedOnlySeparators && digitsBeforeCursor > 0) {
        digits = digits.removeRange(digitsBeforeCursor - 1, digitsBeforeCursor)
        digitsBeforeCursor -= 1
    }

    val phoneDigits = digits.toPhoneDigits()
    if (phoneDigits.length < digits.length && digitsBeforeCursor > 0) {
        // The leading country code was dropped, and it sat before the cursor.
        digitsBeforeCursor -= 1
    }

    val formatted = phoneDigits.formattedPhoneNumber
    return PhoneEdit(formatted, formatted.offsetAfterDigits(digitsBeforeCursor))
}

/** The offset just after this string's first [count] digits: 0 for none, its length for all. */
private fun String.offsetAfterDigits(count: Int): Int {
    if (count <= 0) return 0
    var seen = 0
    forEachIndexed { index, char ->
        if (char.isDigit() && ++seen == count) return index + 1
    }
    return length
}
