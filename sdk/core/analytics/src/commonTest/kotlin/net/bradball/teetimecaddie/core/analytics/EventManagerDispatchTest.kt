package net.bradball.teetimecaddie.core.analytics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EventManagerDispatchTest {
    private val errorLogger = RecordingErrorLogger()
    private val eventManager = EventManager(errorLogger = errorLogger)
    private val screen = AnalyticsScreen.Games(viewName = "Games")

    @Test
    fun everyPluginReceivesTheScreenViewWhenSeveralHandleIt() {
        val first = FirstRecordingPlugin(handles = true)
        val second = SecondRecordingPlugin(handles = true)
        eventManager.registerPlugin(first)
        eventManager.registerPlugin(second)

        eventManager.logScreenView(screen, ScreenType.BOTTOM_SHEET)

        val expected = listOf<Pair<AnalyticsScreen, ScreenType>>(screen to ScreenType.BOTTOM_SHEET)
        assertEquals(expected, first.screenViews)
        assertEquals(expected, second.screenViews)
        assertTrue(errorLogger.exceptions.isEmpty(), "a handled screen view logs no exception")
    }

    @Test
    fun aScreenViewNoPluginHandlesIsLoggedAsNoPlugin() {
        val first = FirstRecordingPlugin(handles = false)
        val second = SecondRecordingPlugin(handles = false)
        eventManager.registerPlugin(first)
        eventManager.registerPlugin(second)

        eventManager.logScreenView(screen)

        assertEquals(1, first.screenViews.size)
        assertEquals(1, second.screenViews.size)
        assertNoPluginLogged()
    }

    @Test
    fun aScreenViewOnlyALaterPluginHandlesIsNotLoggedAsNoPlugin() {
        val first = FirstRecordingPlugin(handles = false)
        val second = SecondRecordingPlugin(handles = true)
        eventManager.registerPlugin(first)
        eventManager.registerPlugin(second)

        eventManager.logScreenView(screen)

        assertEquals(1, first.screenViews.size)
        assertEquals(1, second.screenViews.size)
        assertTrue(errorLogger.exceptions.isEmpty(), "a handled screen view logs no exception")
    }

    @Test
    fun theNoneScreenReachesNoPlugin() {
        val plugin = FirstRecordingPlugin(handles = true)
        eventManager.registerPlugin(plugin)

        eventManager.logScreenView(AnalyticsScreen.None)

        assertTrue(plugin.screenViews.isEmpty())
        assertTrue(errorLogger.exceptions.isEmpty())
    }

    @Test
    fun everyPluginReceivesTheEventWhenSeveralHandleIt() {
        val first = FirstRecordingPlugin(handles = true)
        val second = SecondRecordingPlugin(handles = true)
        eventManager.registerPlugin(first)
        eventManager.registerPlugin(second)

        eventManager.logEvent(AnalyticsEvent.AddPlayersClick)

        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.AddPlayersClick), first.events)
        assertEquals(listOf<AnalyticsEvent>(AnalyticsEvent.AddPlayersClick), second.events)
        assertTrue(errorLogger.exceptions.isEmpty(), "a handled event logs no exception")
    }

    @Test
    fun anEventNoPluginHandlesIsLoggedAsNoPlugin() {
        eventManager.registerPlugin(FirstRecordingPlugin(handles = false))
        eventManager.registerPlugin(SecondRecordingPlugin(handles = false))

        eventManager.logEvent(AnalyticsEvent.AddPlayersClick)

        assertNoPluginLogged()
    }

    private fun assertNoPluginLogged() {
        assertEquals(1, errorLogger.exceptions.size, "exactly one exception is logged")
        assertEquals(LoggableExceptionTypes.NO_PLUGIN.displayName, errorLogger.stateValues["exception-type"])
    }
}

/**
 * Records what it receives. [EventManager.registerPlugin] keeps one plugin per class, so a test
 * that needs two plugins registers one [FirstRecordingPlugin] and one [SecondRecordingPlugin].
 */
private abstract class RecordingPlugin(private val handles: Boolean) : EventPlugin {
    val events = mutableListOf<AnalyticsEvent>()
    val screenViews = mutableListOf<Pair<AnalyticsScreen, ScreenType>>()

    override fun logEvent(event: AnalyticsEvent): Boolean {
        events += event
        return handles
    }

    override fun setUserId(userId: String) = Unit

    override fun logScreenView(screen: AnalyticsScreen, displayMethod: ScreenType): Boolean {
        screenViews += screen to displayMethod
        return handles
    }
}

private class FirstRecordingPlugin(handles: Boolean) : RecordingPlugin(handles)

private class SecondRecordingPlugin(handles: Boolean) : RecordingPlugin(handles)

private class RecordingErrorLogger : ErrorLogger {
    val exceptions = mutableListOf<Throwable>()
    val stateValues = mutableMapOf<String, String>()

    override fun logException(throwable: Throwable) {
        exceptions += throwable
    }

    override fun logMessage(message: String) = Unit

    override fun recordStateValue(key: String, value: String) {
        stateValues[key] = value
    }

    override fun recordStateValue(key: String, value: Boolean) = recordStateValue(key, value.toString())
    override fun recordStateValue(key: String, value: Double) = recordStateValue(key, value.toString())
    override fun recordStateValue(key: String, value: Int) = recordStateValue(key, value.toString())
    override fun recordStateValue(key: String, value: Float) = recordStateValue(key, value.toString())
    override fun recordStateValue(key: String, value: Long) = recordStateValue(key, value.toString())

    override fun setUserId(userId: String) = Unit
}
