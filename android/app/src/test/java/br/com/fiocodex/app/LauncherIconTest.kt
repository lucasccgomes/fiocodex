package br.com.fiocodex.app

import br.com.fiocodex.app.data.*
import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherIconTest {
    private val clear = AppStateResponse()
    private val waiting = clear.copy(items = listOf(WorkItem("1", status = "pending")))
    @Test fun clearQueue() = assertEquals(Expression.Happy, expressionFor(clear, false))
    @Test fun pending() = assertEquals(Expression.Attention, expressionFor(waiting, false))
    @Test fun pause() = assertEquals(Expression.Sleep,
        expressionFor(waiting.copy(server = ServerStatus(paused = true)), false))
    @Test fun sensitive() = assertEquals(Expression.Surprise,
        expressionFor(clear.copy(items = listOf(WorkItem("1", status="pending", action="deploy"))), false))
    @Test fun approval() = assertEquals(Expression.Celebrate, expressionFor(waiting, true))
    @Test fun uncertain() = assertEquals(Expression.Surprise,
        expressionFor(clear.copy(items = listOf(WorkItem("1", status="uncertain"))), false))
}
