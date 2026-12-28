package br.com.fiocodex.app

import br.com.fiocodex.app.data.EventsWebSocketClient
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.screens.formatNullableCount
import br.com.fiocodex.app.ui.screens.formatNullablePercent
import br.com.fiocodex.app.ui.screens.formatNullableTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainRulesTest {

    @Test
    fun onlyPendingItemsAcceptDecisions() {
        val pending = WorkItem(id = "1", status = "pending", action = "publish")
        val approved = WorkItem(id = "2", status = "approved", action = "publish")
        val uncertain = WorkItem(id = "3", status = "uncertain", action = "commit")

        assertTrue(pending.canDecide)
        assertFalse(approved.canDecide)
        assertFalse(uncertain.canDecide)
    }

    @Test
    fun sensitiveActionsRequireExtraProtection() {
        assertTrue(WorkItem(id = "1", action = "publish").isSensitiveAction)
        assertTrue(WorkItem(id = "2", action = "push").isSensitiveAction)
        assertTrue(WorkItem(id = "3", action = "pr").isSensitiveAction)
        assertTrue(WorkItem(id = "4", action = "deploy").isSensitiveAction)
        assertFalse(WorkItem(id = "5", action = "plan").isSensitiveAction)
    }

    @Test
    fun unknownQuotaAndTokensNeverDisplayAsZero() {
        assertEquals("Não informado", formatNullableCount(null))
        assertEquals("Não informado", formatNullableTokens(null))
        assertEquals("Não informada pela API", formatNullablePercent(null))
        assertEquals("42.1k", formatNullableTokens(42100))
        assertEquals("78%", formatNullablePercent(78.0))
    }

    @Test
    fun convertsHttpsToWssForEventsSocket() {
        assertEquals(
            "wss://codex.local.example",
            EventsWebSocketClient.toWebSocketUrl("https://codex.local.example/")
        )
    }
}
