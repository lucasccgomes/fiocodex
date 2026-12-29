package br.com.fiocodex.app

import br.com.fiocodex.app.update.InstallGate
import org.junit.Assert.*
import org.junit.Test

class InstallGateTest {
    @Test fun backgroundWorkersCanInstallButVisibleScreensCannot() {
        var now = 1L
        val gate = InstallGate { now }
        assertTrue(gate.canSubmit())
        gate.started()
        now += 60000L
        assertFalse(gate.canSubmit())
        gate.stopped()
        now += 29999L
        assertFalse(gate.canSubmit())
        now++
        assertTrue(gate.canSubmit())
        gate.started()
        assertFalse(gate.canSubmit())
    }
    @Test fun recreationAndOverlappingActivitiesKeepTheGateClosed() {
        var now = 0L
        val gate = InstallGate { now }
        gate.started()
        gate.started()
        gate.stopped()
        now += 60000L
        assertFalse(gate.canSubmit())
        gate.stopped()
        now += 500L
        gate.started()
        now += 60000L
        assertFalse(gate.canSubmit())
        gate.stopped()
        assertFalse(gate.canSubmit())
    }
}
