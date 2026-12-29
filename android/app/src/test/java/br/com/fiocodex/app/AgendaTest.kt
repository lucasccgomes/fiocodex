package br.com.fiocodex.app

import br.com.fiocodex.app.data.AppStateResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class AgendaTest {
    @Test fun permitsLegacyState() {
        val old = Json.decodeFromString<AppStateResponse>("{}")
        assertFalse(old.scheduleOnline)
        assertTrue(old.tasks.isEmpty())
    }

    @Test fun approvalAndExecutionAreIndependent() {
        val state = Json.decodeFromString<AppStateResponse>(
            """{"scheduleOnline":true,"linuxOffline":true,"tasks":[{"at":100,"deadline":200,"title":"Teste","state":"waiting","reason":"Linux indisponível","approval":"approved","itemId":"example"}]}"""
        )
        assertTrue(state.linuxOffline)
        assertEquals("approved", state.tasks.single().approval)
        assertEquals("waiting", state.tasks.single().state)
        assertEquals("example", state.tasks.single().itemId)
    }
}
