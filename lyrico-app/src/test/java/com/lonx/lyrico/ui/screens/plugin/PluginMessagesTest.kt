package com.lonx.lyrico.ui.screens.plugin

import com.lonx.lyrico.ui.components.message.MessageKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PluginMessagesTest {
    @Test
    fun anUpdateCheckDistinguishesAvailableFailedAndUpToDate() {
        assertEquals(MessageKind.Info, PluginMessage.UpdateCheck(2, 0).feedback("Available").kind)
        assertEquals(MessageKind.Error, PluginMessage.UpdateCheck(2, 1).feedback("Partial failure").kind)
        assertEquals(MessageKind.Success, PluginMessage.UpdateCheck(0, 0).feedback("Latest").kind)
    }

    @Test
    fun diagnosticErrorsOfferCopyAndCloseWhileProgressWaitsForAResult() {
        val error = PluginMessage.UpdateResult("Example", "1", "Incomplete").feedback("Update failed")
        assertNotNull(error.action)
        assertTrue(error.showCloseButton)
        assertTrue(error.durationMillis!! > PluginMessage.Status.INSTALLED.feedback("Installed").durationMillis!!)
        val pending = PluginMessage.Status.WORKING.feedback("Working")
        assertTrue(pending.showProgress)
        assertNull(pending.durationMillis)
    }
}
