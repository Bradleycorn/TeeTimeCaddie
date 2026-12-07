package net.bradball.teetimecaddie.core.extensions

import kotlin.test.Test
import kotlin.test.assertEquals

class PhoneEditTest {

    @Test
    fun typingAtTheEnd_formatsAndKeepsTheCursorAtTheEnd() {
        assertEquals(PhoneEdit("5", 1), formatPhoneEdit("", "5", cursor = 1))
        assertEquals(PhoneEdit("502", 3), formatPhoneEdit("50", "502", cursor = 3))
        assertEquals(PhoneEdit("(502) 5", 7), formatPhoneEdit("502", "5025", cursor = 4))
        assertEquals(PhoneEdit("(502) 555-1", 11), formatPhoneEdit("(502) 555", "(502) 5551", cursor = 10))
    }

    @Test
    fun deletingADigitMidNumber_keepsTheCursorWhereItWas() {
        // "(502) 555-1234" with the second 5 of the exchange deleted.
        assertEquals(
            PhoneEdit("(502) 551-234", 8),
            formatPhoneEdit("(502) 555-1234", "(502) 55-1234", cursor = 8),
        )
    }

    @Test
    fun typingADigitMidNumber_putsTheCursorAfterIt() {
        // A 9 typed after "(502) 5" in "(502) 551-234".
        assertEquals(
            PhoneEdit("(502) 595-1234", 8),
            formatPhoneEdit("(502) 551-234", "(502) 5951-234", cursor = 8),
        )
    }

    @Test
    fun deletingASeparator_deletesTheDigitBeforeIt() {
        // Backspace just after the dash.
        assertEquals(
            PhoneEdit("(502) 551-234", 8),
            formatPhoneEdit("(502) 555-1234", "(502) 5551234", cursor = 9),
        )
        // Backspace just after the closing bracket.
        assertEquals(
            PhoneEdit("(505) 551-234", 3),
            formatPhoneEdit("(502) 555-1234", "(502 555-1234", cursor = 4),
        )
    }

    @Test
    fun deletingASeparatorWithNoDigitBeforeIt_changesNothing() {
        assertEquals(
            PhoneEdit("(502) 555-1234", 0),
            formatPhoneEdit("(502) 555-1234", "502) 555-1234", cursor = 0),
        )
    }

    @Test
    fun deletingTheLastDigit_dropsTheSeparatorBeforeIt() {
        assertEquals(PhoneEdit("502", 3), formatPhoneEdit("(502) 5", "(502) ", cursor = 6))
    }

    @Test
    fun aLeadingCountryCode_isDroppedAndTheCursorFollows() {
        assertEquals(
            PhoneEdit("(502) 555-1234", 14),
            formatPhoneEdit("(150) 255-5123", "(150) 255-51234", cursor = 15),
        )
    }

    @Test
    fun anEleventhDigit_dropsTheLastDigit() {
        // At the end: nothing changes.
        assertEquals(
            PhoneEdit("(502) 555-1234", 14),
            formatPhoneEdit("(502) 555-1234", "(502) 555-12349", cursor = 15),
        )
        // Mid-number: the new digit goes in and the last one falls off, as on Android.
        assertEquals(
            PhoneEdit("(502) 955-5123", 7),
            formatPhoneEdit("(502) 555-1234", "(502) 9555-1234", cursor = 7),
        )
    }

    @Test
    fun pastingAWrittenNumber_formatsIt() {
        assertEquals(PhoneEdit("(502) 555-1234", 14), formatPhoneEdit("", "+1 502.555.1234", cursor = 15))
    }

    @Test
    fun anOutOfRangeCursor_isClamped() {
        assertEquals(PhoneEdit("502", 3), formatPhoneEdit("50", "502", cursor = 99))
        assertEquals(PhoneEdit("502", 0), formatPhoneEdit("50", "502", cursor = -1))
    }
}
