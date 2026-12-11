package net.bradball.teetimecaddie.core.analytics

import net.bradball.teetimecaddie.core.analytics.AnalyticsEvent.AbandonedRegistration
import kotlin.test.Test
import kotlin.test.assertEquals

class AbandonedRegistrationTest {
    @Test
    fun isNamedAbandonedRegistrationAndIsAnOperation() {
        val event = AbandonedRegistration(AbandonedRegistration.Reason.BACK)

        assertEquals("abandoned_registration", event.name)
        assertEquals(EventType.OPERATION, event.type)
    }

    // The logged strings predate the enum. Changing them would split the event's history in two.
    @Test
    fun carriesHowThePersonLeft() {
        val back = AbandonedRegistration(AbandonedRegistration.Reason.BACK)
        val phoneInUse = AbandonedRegistration(AbandonedRegistration.Reason.PHONE_IN_USE)

        assertEquals(mapOf("reason" to "back"), back.parameters())
        assertEquals(mapOf("reason" to "phone_in_use"), phoneInUse.parameters())
    }

    private fun AnalyticsEvent.parameters() = asMap.filterKeys { it != "type" && it != "name" }
}
