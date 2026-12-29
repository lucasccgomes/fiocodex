package br.com.fiocodex.app

import br.com.fiocodex.app.data.*
import org.junit.Assert.*
import org.junit.Test

class RequestOptionsTest {
    @Test fun respectsServerHierarchy() {
        val rows = listOf(
            CategoryItem("1", "Projetos"),
            CategoryItem("2", "FioCodex", "Projetos"),
            CategoryItem("3", "Arquivo", "Projetos", archived = true),
            CategoryItem("4", "Outro", archived = true),
            CategoryItem("5", "Oculto", "Outro"),
            CategoryItem("6", "Ideias", muted = true)
        )
        assertEquals(listOf("Projetos" to "FioCodex", "Ideias" to ""), requestCategories(rows))
        assertTrue(requestCategories(emptyList()).isEmpty())
    }

    @Test fun blocksUnavailableOrExhaustedModels() {
        assertFalse(ModelUsage("a", "quota_reached").acceptsRequest())
        assertFalse(ModelUsage("b", "unavailable").acceptsRequest())
        assertFalse(ModelUsage("c", "exhausted").acceptsRequest())
        assertFalse(ModelUsage("d", "offline").acceptsRequest())
        assertTrue(ModelUsage("c", "warning").acceptsRequest())
    }
}
