package br.com.fiocodex.app.update

/** WorkManager and the activities share the default application process. */
internal class InstallGate(private val clock: () -> Long) {
    private var visible = 0
    private var backgroundAt: Long? = null

    @Synchronized fun started() {
        visible++
    }

    @Synchronized fun stopped() {
        if (visible > 0 && --visible == 0) backgroundAt = clock()
    }

    @Synchronized fun canSubmit(): Boolean =
        visible == 0 && (backgroundAt?.let { clock() - it >= 30_000L } ?: true)
}
