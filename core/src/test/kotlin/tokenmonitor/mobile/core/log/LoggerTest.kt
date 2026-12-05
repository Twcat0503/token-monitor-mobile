package tokenmonitor.mobile.core.log

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoggerTest {
    private val written = mutableListOf<Triple<LogLevel, String, String>>()
    private val sink = LogSink { level, tag, message -> written += Triple(level, tag, message) }

    @Test
    fun `levels below the minimum are dropped`() {
        val logger = Logger(sink, Redactor(), LogLevel.Info)

        logger.log(LogLevel.Verbose, LogArea.Hub, "v")
        logger.log(LogLevel.Debug, LogArea.Hub, "d")
        logger.log(LogLevel.Info, LogArea.Hub, "i")
        logger.log(LogLevel.Error, LogArea.Hub, "e")

        assertEquals(listOf("i", "e"), written.map { it.third })
        assertFalse(logger.isLoggable(LogLevel.Debug))
        assertTrue(logger.isLoggable(LogLevel.Warn))
    }

    @Test
    fun `tags follow the TMM area convention`() {
        Logger(sink, Redactor(), LogLevel.Verbose).log(LogLevel.Warn, LogArea.Stream, "reconnecting")

        assertEquals(Triple(LogLevel.Warn, "TMM/Stream", "reconnecting"), written.single())
    }

    @Test
    fun `messages and throwables are redacted before they reach the sink`() {
        val redactor = Redactor().apply { setHub("https://hub.example.com") }
        val logger = Logger(sink, redactor, LogLevel.Verbose)

        logger.log(
            LogLevel.Error,
            LogArea.Hub,
            "request to https://hub.example.com failed",
            IllegalStateException("bad response from hub.example.com"),
        )

        val message = written.single().third
        assertTrue(message.startsWith("request to <hub> failed\n"))
        assertTrue("IllegalStateException: bad response from <hub>" in message)
        assertFalse("hub.example.com" in message)
    }
}
