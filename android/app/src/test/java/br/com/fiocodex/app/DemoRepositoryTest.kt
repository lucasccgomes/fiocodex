package br.com.fiocodex.app

import br.com.fiocodex.app.data.ApiException
import br.com.fiocodex.app.data.FioCodexApiClient
import br.com.fiocodex.app.data.FioCodexRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class DemoRepositoryTest {

    @Test
    fun reviseRequiresCommentAndCreatesNextVersion() = runTest {
        val repo = FioCodexRepository(FioCodexApiClient())
        val initial = repo.enableDemoMode()
        val syncraV1 = initial.items.first { it.id == "item-syncra-14-v1" }

        try {
            repo.submitDecision(demo = true, item = syncraV1, decision = "revise", comment = "   ", publicConsent = false)
            fail("Expected ValidationError for empty revise comment")
        } catch (expected: ApiException.ValidationError) {
            assertTrue(expected.message.contains("orientação"))
        }

        val updated = repo.submitDecision(
            demo = true,
            item = syncraV1,
            decision = "revise",
            comment = "Deixar abertura mais direta",
            publicConsent = false
        )
        val revised = updated.items.first { it.id == syncraV1.id }
        assertEquals(syncraV1.version + 1, revised.version)
        assertNotEquals(syncraV1.digest, revised.digest)
        assertEquals(syncraV1.body, revised.previousBody)
    }

    @Test
    fun publishApprovalRequiresExplicitPublicConsent() = runTest {
        val repo = FioCodexRepository(FioCodexApiClient())
        val initial = repo.enableDemoMode()
        val syncraV1 = initial.items.first { it.id == "item-syncra-14-v1" }

        try {
            repo.submitDecision(demo = true, item = syncraV1, decision = "approve", comment = "", publicConsent = false)
            fail("Expected ValidationError without public_consent")
        } catch (expected: ApiException.ValidationError) {
            assertTrue(expected.message.contains("pública"))
        }

        val approvedState = repo.submitDecision(
            demo = true,
            item = syncraV1,
            decision = "approve",
            comment = "",
            publicConsent = true
        )
        val approved = approvedState.items.first { it.id == syncraV1.id }
        assertEquals("approved", approved.status)
    }
}
