package br.com.fiocodex.app

import br.com.fiocodex.app.data.ScheduledTask
import br.com.fiocodex.app.ui.screens.*
import org.junit.Assert.*
import org.junit.Test
import kotlinx.serialization.json.Json

class AgendaDetailsTest {
    private val t=ScheduledTask(10,80,"Post","scheduled","approved", publication=true,category="Dia a Dia")
    @Test fun oldPayload() {
        val old=Json.decodeFromString<ScheduledTask>("""{"at":10,"deadline":80,"title":"teste","state":"completed","approval":"none"}""")
        assertTrue(old.guidance().contains("Sem resumo"))
        assertNull(old.finishedAt)
    }
    @Test fun noImplicitCompletion() {
        assertFalse(t.matchesTask("", "Concluídas"))
        assertTrue(t.matchesTask("DIA", "LinkedIn"))
        assertTrue(t.copy(state="uncertain").guidance().contains("não foi confirmado"))
        assertTrue(t.copy(state="failed").guidance().contains("nova aprovação"))
    }
    @Test fun approvalIsNotProof() {
        assertEquals("Agendada",t.editorialLabel())
        assertEquals("Sem confirmação de publicação",t.copy(state="completed").editorialLabel())
        assertEquals("Publicada",t.copy(state="completed",result="Confirmada").editorialLabel())
        assertEquals("Resultado incerto",t.copy(state="uncertain").editorialLabel())
    }
    @Test fun resultSearch() {
        val row=t.copy(state="completed",result="Publicado às 09h")
        assertTrue(row.matchesTask("09h","Concluídas"))
        assertEquals(row.result,row.guidance())
    }
}
