package br.com.fiocodex.app.alerts

internal enum class PendingChange { EMPTY, NEW, FEWER, UNCHANGED }

internal fun pendingChange(previous: Set<String>, current: Set<String>): PendingChange = when {
    current.isEmpty() -> PendingChange.EMPTY
    current.any { it !in previous } -> PendingChange.NEW
    current.size < previous.size -> PendingChange.FEWER
    else -> PendingChange.UNCHANGED
}
