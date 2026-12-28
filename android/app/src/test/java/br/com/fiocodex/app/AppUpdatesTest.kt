package br.com.fiocodex.app

import br.com.fiocodex.app.update.AppUpdates
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Test

class AppUpdatesTest {
    @Test fun onlyInstalledVersionsConfirmUpdates() {
        assertFalse(AppUpdates.updateConfirmed(null, 6))
        assertFalse(AppUpdates.updateConfirmed(5, 6))
        assertFalse(AppUpdates.updateConfirmed(5, -1))
        assertTrue(AppUpdates.updateConfirmed(6, 6))
        assertTrue(AppUpdates.updateConfirmed(7, 6))
    }

    @Test fun comparesNumbersInsteadOfStrings() {
        assertTrue(AppUpdates.newer("v0.1.10", "0.1.9"))
        assertTrue(AppUpdates.newer("v1.0.0", "0.99.99"))
        assertFalse(AppUpdates.newer("v0.1.3", "0.1.3"))
        assertFalse(AppUpdates.newer("v0.1.2", "0.1.3"))
    }

    @Test fun ignoresInvalidTags() {
        listOf("main","1.0.0","v1.2.3-rc","v2.0","v2.0.0/evil","v9999999999999.0.0").forEach {
            assertFalse(AppUpdates.newer(it, "0.1.2"))
        }
        assertEquals("FioCodex-v1.0.0.apk", AppUpdates.expectedAssetName("v1.0.0"))
    }

    @Test fun redirectsStayOnTrustedHosts() {
        assertTrue(AppUpdates.isAllowedGitHubUrl("https://release-assets.githubusercontent.com/a".toHttpUrl()))
        listOf("http://github.com", "https://github.com.other.net", "https://example.com@github.com",
            "https://github.com:444", "https://untrusted.githubusercontent.com").forEach {
            assertFalse(AppUpdates.isAllowedGitHubUrl(it.toHttpUrl()))
        }
    }
}
