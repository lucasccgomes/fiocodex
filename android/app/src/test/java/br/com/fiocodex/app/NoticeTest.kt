package br.com.fiocodex.app

import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.navigation.FioCodexRoute
import br.com.fiocodex.app.ui.screens.groupedNotices
import org.junit.Assert.*
import org.junit.Test

class NoticeTest {
    private val sample = WorkItem("a", "Automações", "Falhas", "Backup de teste",
        action = "plan", target = "Somente ciência", status = "pending",
        noticeAt = "2026-01-01T06:00:00Z")

    @Test fun noticesCannotAuthorize() {
        for (item in listOf(sample, sample.copy(notice = true, action = "publish"))) {
            assertTrue(item.isFailure)
            assertFalse(item.canDecide || item.isPublishAction || item.isGitAction)
        }
        val actual = sample.copy(notice = false)
        assertTrue(actual.canDecide && actual.isGitAction)
        assertFalse(actual.copy(category = "LinkedIn").isGitAction)
        assertTrue(actual.copy(action = "publish").isPublishAction)
    }

    @Test fun preserveOccurrencesAndSortByOriginalDate() {
        val recent = sample.copy(id = "b", noticeAt = "2026-01-01T12:00:00Z")
        val groups = groupedNotices(listOf(sample.copy(updatedAt = "2027-01-01T00:00:00Z"),
            recent, sample.copy(id = "c", title = "Outro serviço"), sample.copy(notice = false)))
        assertEquals(2, groups.size)
        assertEquals(listOf("b","a"), groups.first().map { it.id })
        assertEquals("notices|b", FioCodexRoute.Notices("b").serialize())
    }

    @Test fun removeOnlyBoilerplateFromNotices() {
        val item = sample.copy(body = "Erro no serviço.\n\nComente para pedir uma análise do Codex.")
        assertEquals("Erro no serviço.", item.summaryText)
        assertEquals(item.body, item.copy(notice = false).summaryText)
    }
}
