package br.com.fiocodex.app.alerts

import org.junit.Assert.assertEquals
import org.junit.Test

class PendingChangeTest {
    private val previous = setOf("a:1", "b:1")

    @Test fun removedOne() = assertEquals(PendingChange.FEWER, pendingChange(previous, setOf("a:1")))
    @Test fun removedLast() = assertEquals(PendingChange.EMPTY, pendingChange(previous, emptySet()))
    @Test fun sameItems() = assertEquals(PendingChange.UNCHANGED, pendingChange(previous, setOf("b:1", "a:1")))
    @Test fun revised() = assertEquals(PendingChange.NEW, pendingChange(previous, setOf("a:2")))
    @Test fun added() = assertEquals(PendingChange.NEW, pendingChange(previous, previous + "c:1"))
}
