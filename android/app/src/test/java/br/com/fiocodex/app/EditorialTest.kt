package br.com.fiocodex.app

import br.com.fiocodex.app.data.*
import br.com.fiocodex.app.ui.screens.*
import br.com.fiocodex.app.ui.state.FioCodexUiState
import org.junit.Assert.*
import org.junit.Test

class EditorialTest {
    private val post=WorkItem("post",category="LinkedIn",action="publish",status="approved")
    private val row=ScheduledTask(1000,2800,"Exemplo","scheduled","approved",publication=true,itemId="post")
    private fun entry(task:ScheduledTask)=buildLinkedInEditorialEntries(
        FioCodexUiState(appState=AppStateResponse(items=listOf(post),tasks=listOf(task)))).single()
    @Test fun mergeAndConfirm() {
        assertTrue(entry(row).isApproved)
        assertTrue(entry(row).isScheduled)
        assertFalse(entry(row).isPublishedConfirmed)
        assertTrue(entry(row.copy(state="completed")).isUncertain)
        assertTrue(entry(row.copy(state="completed",result="OK")).isPublishedConfirmed)
        assertFalse(entry(row.copy(state="uncertain",result="OK")).isPublishedConfirmed)
    }
    @Test fun noScheduleWithoutTime() {
        val item=post.copy(status="running")
        val row=buildLinkedInEditorialEntries(FioCodexUiState(appState=AppStateResponse(items=listOf(item)))).single()
        assertFalse(row.isScheduled)
        assertEquals("Em preparação",row.statusLabel)
    }
    @Test fun links() {
        val url="https://www.linkedin.com/feed/update/urn:li:activity:123/"
        assertNull(safeLinkedInPostUrl(url,false))
        assertNull(safeLinkedInPostUrl("https://www.linkedin.com.example.org/posts/test",true))
        assertEquals(url,safeLinkedInPostUrl(url+"?tracking=1",true))
    }
}
