package net.bradball.teetimecaddie.core.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class AnalyticsScreenEqualityTest {
    private val builders: List<(String) -> AnalyticsScreen> = listOf(
        AnalyticsScreen::Login,
        AnalyticsScreen::CreateAccount,
        AnalyticsScreen::Profile,
        AnalyticsScreen::Games,
        AnalyticsScreen::NewGame,
        AnalyticsScreen::GameDetails,
    )

    @Test
    fun screensBuiltWithTheSameArgumentsAreEqual() {
        builders.forEach { build ->
            val first = build("SomeView")
            val second = build("SomeView")

            assertEquals(first, second)
            assertEquals(first.hashCode(), second.hashCode())
        }
    }

    @Test
    fun screensWithDifferentViewNamesAreNotEqual() {
        builders.forEach { build ->
            assertNotEquals(build("SomeView"), build("OtherView"))
        }
    }

    @Test
    fun differentScreensWithTheSameViewNameAreNotEqual() {
        val screens = builders.map { it("SomeView") }

        assertEquals(screens.size, screens.toSet().size)
    }

    @Test
    fun keepsEachScreensName() {
        assertEquals(
            listOf("Login", "CreateAccount", "Profile", "Games", "NewGame", "GameDetails"),
            builders.map { it("SomeView").name },
        )
        assertEquals("SomeView", AnalyticsScreen.Login("SomeView").viewName)
    }
}
