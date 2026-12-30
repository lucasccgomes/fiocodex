package br.com.fiocodex.app

import br.com.fiocodex.app.update.AppUpdates
import br.com.fiocodex.app.update.maySupersede
import br.com.fiocodex.app.update.UpdateQueue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Test

class AppUpdatesTest {
    @Test fun keepCurrentSessionUntilVerifiedNewerReleaseAfterTimeout() {
        val started = 10L
        val due = started + 900_000L
        assertFalse(maySupersede(31, 31, started, due, false))
        assertFalse(maySupersede(31, 30, started, due, false))
        assertFalse(maySupersede(31, -1, started, due, false))
        assertFalse(maySupersede(31, 32, started, due - 1, false))
        assertFalse(maySupersede(31, 32, started, due, true))
        assertFalse(maySupersede(31, 32, 0, due, false))
        assertTrue(maySupersede(31, 32, started, due, false))
    }

    @Test fun pairedInstallerOriginMatchesDownloadWithoutCredentials() {
        val source = br.com.fiocodex.app.update.HybridSource(
            "https://test.invalid", "private-example", okhttp3.OkHttpClient()
        )
        assertEquals("https://test.invalid/v1/updates/v0.2.21.apk",
            source.address("/v1/updates/v0.2.21.apk").toString())
        assertThrows(IllegalArgumentException::class.java) {
            source.address("/v1/updates/v0.2.21.apk?extra=1")
        }
    }
    @Test fun overlappingChecksObserveThePreviousSubmission() = runTest {
        val history = mutableListOf<String>()
        val periodic = launch {
            UpdateQueue.run {
                history += "checking"
                delay(100)
                history += "submitted"
            }
        }
        val release = launch { UpdateQueue.run { history += "recheck" } }
        periodic.join()
        release.join()
        assertEquals(listOf("checking", "submitted", "recheck"), history)
    }

    @Test fun failedCheckReleasesTheQueue() = runTest {
        val failed = runCatching { UpdateQueue.run<Unit> { error("offline") } }
        assertTrue(failed.isFailure)
        assertTrue(UpdateQueue.run { true })
    }

    @Test fun privateReleaseMustMatchApkVersionAndLegacyMetadataIsSupported() {
        assertTrue(AppUpdates.matchesVersionCode(23, 23))
        assertTrue(AppUpdates.matchesVersionCode(-1, 23))
        assertFalse(AppUpdates.matchesVersionCode(22, 23))
        assertFalse(AppUpdates.matchesVersionCode(23, 22))
        assertFalse(AppUpdates.matchesVersionCode(0, 23))
    }

    @Test fun pairedRequestsCannotLeaveTheServer() {
        val client = okhttp3.OkHttpClient()
        fun source(origin: String) = br.com.fiocodex.app.update.HybridSource(origin, "test", client)
        for (url in listOf("http://test.invalid", "https://user@test.invalid", "https://test.invalid:8443", "https://test.invalid/a")) {
            assertThrows(IllegalArgumentException::class.java) { source(url) }
        }
        val api = source("https://test.invalid")
        for (path in listOf("//other.invalid", "/v1/state", "/v1/updates/../x.apk", "/v1/updates/latest?x")) {
            assertThrows(IllegalArgumentException::class.java) { api.open(path) }
        }
    }
    @Test fun releaseUsesStaticFile() {
        val url = AppUpdates.RELEASES_LATEST_URL.toHttpUrl()
        assertEquals("github.com", url.host)
        assertTrue(url.encodedPath.endsWith("/releases/latest/download/fiocodex-update.json"))
        assertFalse(AppUpdates.isAllowedGitHubUrl("https://api.github.com/".toHttpUrl()))
    }

    @Test fun rejectsInvalidSizeAndModifiedFiles() {
        val file = java.io.File.createTempFile("fio", ".apk")
        val digest = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        try {
            file.writeText("abc")
            assertTrue(AppUpdates.matchesRelease(file, 3, digest))
            assertFalse(AppUpdates.matchesRelease(file, 2, digest))
            assertFalse(AppUpdates.validMetadata(AppUpdates.MAX_APK_BYTES + 1, digest))
            assertFalse(AppUpdates.validMetadata(3, "bad"))
            file.writeText("xyz")
            assertFalse(AppUpdates.matchesRelease(file, 3, digest))
        } finally { file.delete() }
    }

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
