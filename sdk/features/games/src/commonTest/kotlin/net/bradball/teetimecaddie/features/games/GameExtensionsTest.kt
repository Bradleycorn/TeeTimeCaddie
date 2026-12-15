package net.bradball.teetimecaddie.features.games

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import net.bradbal.teetimecaddie.core.storage.documents.GameDocument
import net.bradbal.teetimecaddie.core.storage.documents.GameInviteeDocument
import net.bradbal.teetimecaddie.core.storage.documents.GamePlayerDocument
import net.bradbal.teetimecaddie.core.storage.documents.GameTeeTimeDocument
import net.bradball.teetimecaddie.core.models.Course
import net.bradball.teetimecaddie.core.models.GameInvitee
import net.bradball.teetimecaddie.core.models.InviteStatus
import net.bradball.teetimecaddie.features.games.extensions.courseKey
import net.bradball.teetimecaddie.features.games.extensions.toDocument
import net.bradball.teetimecaddie.features.games.extensions.toInviteesDocument
import net.bradball.teetimecaddie.features.games.extensions.toModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GameExtensionsTest {

    // MARK: courseKey

    @Test
    fun courseKey_ignoresCase() {
        assertEquals(courseKey("Pebble Beach"), courseKey("pEBBLE bEACH"))
    }

    @Test
    fun courseKey_ignoresLeadingTrailingAndRepeatedSpaces() {
        assertEquals("pebble beach", courseKey("  Pebble \t  Beach  "))
    }

    @Test
    fun courseKey_replacesSlashesSoItIsAValidDocumentId() {
        assertEquals("torrey pines n-s", courseKey("Torrey Pines N/S"))
    }

    // MARK: mappers

    private val organizer = GamePlayerDocument(playerId = "brad", name = "Brad Ball", phone = "5025551234")

    private fun document(vararg teeTimes: GameTeeTimeDocument) = GameDocument(
        organizerId = "brad",
        courseId = "pebble beach",
        courseName = "Pebble Beach",
        date = LocalDate(2026, 6, 13),
        teeTimes = teeTimes.toList(),
        playerIds = listOf("brad"),
        invitees = emptyMap(),
        invitedPhones = emptyList(),
        createdAt = null
    ).also { it.id = "game-1" }

    @Test
    fun gameDocument_toModel_listsInviteesInTheOrderTheyWereAdded() {
        val invitees = mapOf(
            "4155550188" to GameInviteeDocument("Matt Chen", null, "PENDING", order = 1),
            "4155550142" to GameInviteeDocument("Jeff Morrison", "jeff", "ACCEPTED_LATER", order = 0)
        )

        val game = document().copy(invitees = invitees).also { it.id = "game-1" }.toModel()

        assertEquals(
            listOf(
                // An unrecognised status reads as PENDING.
                GameInvitee("Jeff Morrison", "4155550142", "jeff", InviteStatus.PENDING),
                GameInvitee("Matt Chen", "4155550188", null, InviteStatus.PENDING)
            ),
            game.invitees
        )
    }

    @Test
    fun toInviteesDocument_keysEachInviteeByPhoneAndRecordsTheirPosition() {
        val invitees = listOf(
            GameInvitee("Jeff Morrison", "4155550142", "jeff", InviteStatus.PENDING),
            GameInvitee("Matt Chen", "4155550188", null, InviteStatus.PENDING)
        )

        assertEquals(
            mapOf(
                "4155550142" to GameInviteeDocument("Jeff Morrison", "jeff", "PENDING", order = 0),
                "4155550188" to GameInviteeDocument("Matt Chen", null, "PENDING", order = 1)
            ),
            invitees.toInviteesDocument()
        )
    }

    @Test
    fun gameDocument_toModel_carriesTheCourseAndOrganizer() {
        val game = document(GameTeeTimeDocument(LocalTime(9, 0), 4, listOf(organizer))).toModel()

        assertEquals("game-1", game.id)
        assertEquals(Course(id = "pebble beach", name = "Pebble Beach"), game.course)
        assertEquals("brad", game.organizerId)
        assertEquals("Brad Ball", game.teeTimes.single().players.single().name)
        assertEquals(1, game.teeTimes.single().filled)
        assertEquals(3, game.teeTimes.single().openSlots)
    }

    @Test
    fun gameDocument_toModel_ordersTeeTimesEarliestFirst() {
        val game = document(
            GameTeeTimeDocument(LocalTime(9, 10), 4, emptyList()),
            GameTeeTimeDocument(LocalTime(9, 0), 4, listOf(organizer))
        ).toModel()

        assertEquals(listOf(LocalTime(9, 0), LocalTime(9, 10)), game.teeTimes.map { it.time })
    }

    @Test
    fun gameDocument_toModel_requiresAnId() {
        val withoutId = document().also { it.id = null }

        assertFailsWith<IllegalArgumentException> { withoutId.toModel() }
    }

    @Test
    fun gameTeeTime_roundTripsThroughItsDocument() {
        val teeTimeDocument = GameTeeTimeDocument(LocalTime(7, 45), 2, listOf(organizer))

        assertEquals(teeTimeDocument, teeTimeDocument.toModel().toDocument())
    }
}
