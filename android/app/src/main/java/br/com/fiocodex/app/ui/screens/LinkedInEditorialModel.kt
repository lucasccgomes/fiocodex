package br.com.fiocodex.app.ui.screens

import br.com.fiocodex.app.data.AuditEvent
import br.com.fiocodex.app.data.ScheduledTask
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.state.FioCodexUiState
import java.net.URI
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal val LINKEDIN_BRAZIL_ZONE: ZoneId = ZoneId.of("America/Sao_Paulo")
internal val LINKEDIN_PT_BR: Locale = Locale.forLanguageTag("pt-BR")

internal val linkedInTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm", LINKEDIN_PT_BR)
internal val linkedInDateTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM · HH:mm", LINKEDIN_PT_BR)
internal val linkedInDateTimeSecFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm:ss", LINKEDIN_PT_BR)
internal val linkedInDayHeaderFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, dd/MM", LINKEDIN_PT_BR)
internal val linkedInMonthYearFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMMM yyyy", LINKEDIN_PT_BR)
internal val linkedInShortDayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM", LINKEDIN_PT_BR)

internal enum class LinkedInHubView(val label: String) {
    OVERVIEW("Visão geral"),
    CALENDAR("Calendário"),
    HISTORY("Histórico")
}

internal enum class LinkedInCalendarMode(val label: String) {
    WEEK("Semanal"),
    MONTH("Mensal")
}

internal enum class LinkedInStatusFilter(val label: String) {
    ALL("Todas"),
    PENDING_REVIEW("Para aprovar"),
    APPROVED("Aprovadas"),
    SCHEDULED("Agendadas"),
    PUBLISHED_CONFIRMED("Publicadas"),
    FAILED("Falhas"),
    UNCERTAIN("Incertezas"),
    REJECTED_CANCELLED("Recusadas")
}

internal enum class LinkedInEditorialBucket(val label: String) {
    PENDING_REVIEW("Para aprovar"),
    APPROVED("Aprovada"),
    SCHEDULED("Agendada"),
    UNSCHEDULED("Sem horário"),
    PUBLISHED_CONFIRMED("Publicada"),
    FAILED("Falha"),
    UNCERTAIN("Incerteza"),
    REJECTED_CANCELLED("Recusada / Cancelada")
}

internal data class LinkedInEditorialEntry(
    val key: String,
    val title: String,
    val subcategory: String,
    val task: ScheduledTask?,
    val item: WorkItem?,
    val primaryBucket: LinkedInEditorialBucket,
    val isPendingReview: Boolean,
    val isApproved: Boolean,
    val isScheduled: Boolean,
    val isPublishedConfirmed: Boolean,
    val isFailed: Boolean,
    val isUncertain: Boolean,
    val isRejectedOrCancelled: Boolean,
    val isRecovered: Boolean,
    val plannedAtSec: Long?,
    val deadlineAtSec: Long?,
    val replacementAtSec: Long?,
    val startedAtSec: Long?,
    val finishedAtSec: Long?,
    val calendarDate: LocalDate?,
    val sortEpochSec: Long?,
    val statusLabel: String,
    val approvalLabel: String,
    val summaryText: String,
    val resultText: String,
    val reasonText: String,
    val safePublishedUrl: String?
)

internal data class LinkedInTodaySummary(
    val date: LocalDate,
    val totalCount: Int,
    val pendingReviewCount: Int,
    val approvedCount: Int,
    val scheduledCount: Int,
    val publishedConfirmedCount: Int,
    val failedCount: Int,
    val uncertainCount: Int,
    val nextScheduled: LinkedInEditorialEntry?
)

internal data class LinkedInDayIndicators(
    val total: Int,
    val hasIssue: Boolean,
    val hasPending: Boolean,
    val hasPublished: Boolean,
    val hasScheduledOrApproved: Boolean
)

private val ACTIVE_SCHEDULE_STATES = setOf("scheduled", "due", "running", "waiting", "delayed")
private val FAILED_TASK_STATES = setOf("failed", "expired", "skipped")
private val SAFE_LINKEDIN_HOSTS = setOf("linkedin.com", "www.linkedin.com")
private val SAFE_LINKEDIN_PATH = Regex("^/(posts|feed/update)/[A-Za-z0-9_:%.-]+/?$")

internal fun epochSecondsToBrazil(epochSeconds: Long?): ZonedDateTime? {
    if (epochSeconds == null || epochSeconds <= 0L) return null
    return runCatching { Instant.ofEpochSecond(epochSeconds).atZone(LINKEDIN_BRAZIL_ZONE) }.getOrNull()
}

internal fun parseIsoToBrazil(raw: String?): ZonedDateTime? {
    if (raw.isNullOrBlank()) return null
    return runCatching { Instant.parse(raw.trim()).atZone(LINKEDIN_BRAZIL_ZONE) }.getOrNull()
}

internal fun formatTimeBrazil(epochSeconds: Long?): String? =
    epochSecondsToBrazil(epochSeconds)?.format(linkedInTimeFormatter)

internal fun formatDateTimeBrazil(epochSeconds: Long?): String? =
    epochSecondsToBrazil(epochSeconds)?.format(linkedInDateTimeFormatter)

internal fun formatDateTimeSecBrazil(epochSeconds: Long?): String? =
    epochSecondsToBrazil(epochSeconds)?.format(linkedInDateTimeSecFormatter)

internal fun formatDurationSeconds(startedAtSec: Long?, finishedAtSec: Long?): String? {
    if (startedAtSec == null || finishedAtSec == null || startedAtSec <= 0L || finishedAtSec < startedAtSec) {
        return null
    }
    val elapsed = finishedAtSec - startedAtSec
    val minutes = elapsed / 60L
    val seconds = elapsed % 60L
    return if (minutes > 0L) "${minutes} min ${seconds} s" else "${seconds} s"
}

internal fun safeLinkedInPostUrl(rawUrl: String?, isConfirmedPublished: Boolean): String? {
    if (!isConfirmedPublished || rawUrl.isNullOrBlank()) return null
    val trimmed = rawUrl.trim()
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    val path = uri.rawPath ?: return null
    if (scheme != "https") return null
    if (uri.userInfo != null) return null
    if (uri.port != -1) return null
    if (host !in SAFE_LINKEDIN_HOSTS) return null
    if (path.contains("..") || !SAFE_LINKEDIN_PATH.matches(path)) return null
    return "https://$host$path"
}

internal fun collectLinkedInSubcategories(uiState: FioCodexUiState): List<String> {
    val fromCategories = uiState.appState.categories
        .filter { it.parent.equals("LinkedIn", ignoreCase = true) && !it.archived }
        .map { it.name.trim() }
        .filter { it.isNotBlank() }

    val fromItems = uiState.appState.items
        .filter { it.category.equals("LinkedIn", ignoreCase = true) }
        .map { it.subcategory.trim() }
        .filter { it.isNotBlank() }

    val fromTasks = uiState.appState.tasks
        .filter { it.publication }
        .map { it.category.trim() }
        .filter { it.isNotBlank() }

    return (fromCategories + fromItems + fromTasks)
        .distinctBy { it.lowercase(LINKEDIN_PT_BR) }
        .ifEmpty { listOf("Syncra Web", "Dia a Dia") }
}

internal fun buildLinkedInEditorialEntries(uiState: FioCodexUiState): List<LinkedInEditorialEntry> {
    val linkedInItems = uiState.appState.items.filter { it.category.equals("LinkedIn", ignoreCase = true) }
    val itemsById = uiState.appState.items.associateBy { it.id }
    val referencedItemIds = mutableSetOf<String>()
    val entries = mutableListOf<LinkedInEditorialEntry>()

    val linkedInTasks = uiState.appState.tasks.filter { task ->
        val linked = task.itemId?.let { itemsById[it] }
        task.publication || linked?.category.equals("LinkedIn", ignoreCase = true) == true
    }

    linkedInTasks.forEachIndexed { index, task ->
        val linkedItem = task.itemId?.let { itemsById[it] }
        if (linkedItem != null) {
            referencedItemIds += linkedItem.id
        }
        val keyBase = task.occurrenceId.ifBlank { "${task.at}|${task.itemId ?: task.title}|$index" }
        entries += toEditorialEntry(
            key = "task:$keyBase",
            task = task,
            item = linkedItem,
            uncertainItemIds = uiState.uncertainItemIds
        )
    }

    linkedInItems.forEach { item ->
        if (item.id !in referencedItemIds) {
            entries += toEditorialEntry(
                key = "item:${item.id}",
                task = null,
                item = item,
                uncertainItemIds = uiState.uncertainItemIds
            )
        }
    }

    return entries.sortedWith(
        compareByDescending<LinkedInEditorialEntry> { it.sortEpochSec ?: Long.MIN_VALUE }
            .thenBy { it.title.lowercase(LINKEDIN_PT_BR) }
    )
}

private fun toEditorialEntry(
    key: String,
    task: ScheduledTask?,
    item: WorkItem?,
    uncertainItemIds: Set<String>
): LinkedInEditorialEntry {
    val taskState = task?.state?.lowercase(Locale.ROOT).orEmpty()
    val taskApproval = task?.approval?.lowercase(Locale.ROOT).orEmpty()
    val itemStatus = item?.status?.lowercase(Locale.ROOT).orEmpty()
    val isPublication = (task?.publication == true) || (item?.isPublishAction == true)

    val isUncertain = (item?.id != null && item.id in uncertainItemIds) ||
        itemStatus == "uncertain" ||
        taskState == "uncertain" || (isPublication && (
            (taskState == "completed" && task?.result.isNullOrBlank()) ||
            (task == null && itemStatus == "done")))

    val isPublishedConfirmed = !isUncertain && task?.publication == true &&
        taskState == "completed" && task.result.isNotBlank()

    val isFailed = !isUncertain && !isPublishedConfirmed && (
        taskState in FAILED_TASK_STATES || itemStatus == "failed"
        )

    val isRejectedOrCancelled = !isUncertain && !isPublishedConfirmed && !isFailed && (
        taskState == "cancelled" ||
            taskApproval in setOf("rejected", "cancelled") ||
            itemStatus == "rejected"
        )

    val isPendingReview = !isUncertain && !isPublishedConfirmed && !isFailed && !isRejectedOrCancelled && (
        item?.canDecide == true ||
            itemStatus == "changes" ||
            taskApproval in setOf("pending", "changes")
        )

    val isScheduled = !isUncertain && !isPublishedConfirmed && !isFailed && !isRejectedOrCancelled &&
        task != null && taskState in ACTIVE_SCHEDULE_STATES

    val isApproved = !isUncertain && !isPublishedConfirmed && !isFailed && !isRejectedOrCancelled && !isPendingReview && (
        taskApproval == "approved" || itemStatus == "approved" ||
            (task != null && taskState == "completed" && !isPublication) ||
            (task == null && itemStatus == "done" && !isPublication)
        )

    val primaryBucket = when {
        isUncertain -> LinkedInEditorialBucket.UNCERTAIN
        isFailed -> LinkedInEditorialBucket.FAILED
        isPublishedConfirmed -> LinkedInEditorialBucket.PUBLISHED_CONFIRMED
        isRejectedOrCancelled -> LinkedInEditorialBucket.REJECTED_CANCELLED
        isPendingReview -> LinkedInEditorialBucket.PENDING_REVIEW
        isApproved -> LinkedInEditorialBucket.APPROVED
        isScheduled -> LinkedInEditorialBucket.SCHEDULED
        else -> LinkedInEditorialBucket.UNSCHEDULED
    }

    val plannedAtSec = task?.at?.takeIf { it > 0L }
    val deadlineAtSec = task?.deadline?.takeIf { it > 0L }
    val replacementAtSec = task?.replacementAt?.takeIf { it > 0L }
    val startedAtSec = task?.startedAt?.takeIf { it > 0L }
    val finishedAtSec = task?.finishedAt?.takeIf { it > 0L }
    val itemUpdatedBrazil = parseIsoToBrazil(item?.updatedAt)

    val calendarDate = epochSecondsToBrazil(replacementAtSec ?: plannedAtSec)?.toLocalDate()
        ?: epochSecondsToBrazil(finishedAtSec)?.toLocalDate()
        ?: epochSecondsToBrazil(startedAtSec)?.toLocalDate()
        ?: itemUpdatedBrazil?.toLocalDate()

    val sortEpochSec = plannedAtSec
        ?: finishedAtSec
        ?: startedAtSec
        ?: itemUpdatedBrazil?.toEpochSecond()

    val subcategory = task?.category?.trim()?.takeIf { it.isNotBlank() }
        ?: item?.subcategory?.trim()?.takeIf { it.isNotBlank() }
        ?: ""

    val title = item?.title?.trim()?.takeIf { it.isNotBlank() }
        ?: task?.title?.trim()?.takeIf { it.isNotBlank() }
        ?: "Publicação LinkedIn"

    val statusLabel = resolveStatusLabel(
        primaryBucket = primaryBucket,
        taskState = taskState,
        itemStatus = itemStatus,
        isScheduled = isScheduled,
        isApproved = isApproved
    )

    val approvalLabel = resolveApprovalLabel(taskApproval = taskApproval, itemStatus = itemStatus)
    val safeUrl = safeLinkedInPostUrl(
        rawUrl = task?.publishedUrl,
        isConfirmedPublished = isPublishedConfirmed && taskState == "completed"
    )

    return LinkedInEditorialEntry(
        key = key,
        title = title,
        subcategory = subcategory,
        task = task,
        item = item,
        primaryBucket = primaryBucket,
        isPendingReview = isPendingReview,
        isApproved = isApproved,
        isScheduled = isScheduled,
        isPublishedConfirmed = isPublishedConfirmed,
        isFailed = isFailed,
        isUncertain = isUncertain,
        isRejectedOrCancelled = isRejectedOrCancelled,
        isRecovered = task?.recovered == true,
        plannedAtSec = plannedAtSec,
        deadlineAtSec = deadlineAtSec,
        replacementAtSec = replacementAtSec,
        startedAtSec = startedAtSec,
        finishedAtSec = finishedAtSec,
        calendarDate = calendarDate,
        sortEpochSec = sortEpochSec,
        statusLabel = statusLabel,
        approvalLabel = approvalLabel,
        summaryText = task?.summary?.trim().orEmpty(),
        resultText = if (isPublishedConfirmed) task?.result?.trim().orEmpty() else "",
        reasonText = task?.reason?.trim().orEmpty(),
        safePublishedUrl = safeUrl
    )
}

private fun resolveStatusLabel(
    primaryBucket: LinkedInEditorialBucket,
    taskState: String,
    itemStatus: String,
    isScheduled: Boolean,
    isApproved: Boolean
): String = when (primaryBucket) {
    LinkedInEditorialBucket.UNSCHEDULED -> when(itemStatus) {
        "running" -> "Em preparação"
        "expired" -> "Prazo vencido"
        else -> "Sem horário"
    }
    LinkedInEditorialBucket.UNCERTAIN -> "Resultado incerto"
    LinkedInEditorialBucket.PUBLISHED_CONFIRMED -> "Publicada"
    LinkedInEditorialBucket.FAILED -> when (taskState) {
        "expired" -> "Prazo vencido"
        "skipped" -> "Não executada"
        else -> "Falhou"
    }
    LinkedInEditorialBucket.REJECTED_CANCELLED -> when {
        itemStatus == "rejected" -> "Recusada"
        else -> "Cancelada"
    }
    LinkedInEditorialBucket.PENDING_REVIEW -> when {
        itemStatus == "changes" -> "Ajustes solicitados"
        else -> "Para aprovar"
    }
    LinkedInEditorialBucket.APPROVED -> when {
        taskState == "completed" || itemStatus == "done" -> "Concluída"
        taskState == "running" -> "Aprovada · Em execução"
        taskState == "waiting" -> "Aprovada · Aguardando"
        taskState == "delayed" -> "Aprovada · Atrasada"
        taskState == "due" -> "Aprovada · Na fila"
        isScheduled -> "Aprovada · Agendada"
        else -> "Aprovada"
    }
    LinkedInEditorialBucket.SCHEDULED -> when (taskState) {
        "running" -> "Em execução"
        "waiting" -> "Aguardando"
        "delayed" -> "Atrasada"
        "due" -> "Na fila"
        "scheduled" -> if (isApproved) "Agendada · Aprovada" else "Agendada"
        else -> "Agendada"
    }
}

private fun resolveApprovalLabel(taskApproval: String, itemStatus: String): String {
    val source = taskApproval.ifBlank { itemStatus }
    return when (source) {
        "pending" -> "Pendente"
        "approved", "done" -> "Aprovada"
        "rejected" -> "Recusada"
        "changes" -> "Ajustes solicitados"
        "expired" -> "Vencida"
        "possible" -> "Pode precisar"
        "required" -> "Será necessária"
        "none" -> "Dispensada"
        "cancelled" -> "Cancelada"
        "uncertain" -> "Incerta"
        else -> "Não informada"
    }
}

internal fun LinkedInEditorialEntry.matchesCategory(selectedCategory: String): Boolean {
    if (selectedCategory.equals("Todas", ignoreCase = true) || selectedCategory.isBlank()) return true
    return subcategory.equals(selectedCategory, ignoreCase = true)
}

internal fun LinkedInEditorialEntry.matchesStatusFilter(filter: LinkedInStatusFilter): Boolean = when (filter) {
    LinkedInStatusFilter.ALL -> true
    LinkedInStatusFilter.PENDING_REVIEW -> isPendingReview
    LinkedInStatusFilter.APPROVED -> isApproved
    LinkedInStatusFilter.SCHEDULED -> isScheduled
    LinkedInStatusFilter.PUBLISHED_CONFIRMED -> isPublishedConfirmed
    LinkedInStatusFilter.FAILED -> isFailed
    LinkedInStatusFilter.UNCERTAIN -> isUncertain
    LinkedInStatusFilter.REJECTED_CANCELLED -> isRejectedOrCancelled
}

internal fun LinkedInEditorialEntry.matchesQuery(query: String): Boolean {
    val q = query.trim()
    if (q.isBlank()) return true
    return listOfNotNull(
        title,
        subcategory,
        statusLabel,
        approvalLabel,
        summaryText,
        resultText,
        reasonText,
        item?.body,
        item?.digest,
        item?.shortDigest,
        item?.target,
        item?.versionLabel
    ).any { it.contains(q, ignoreCase = true) }
}

internal fun computeLinkedInTodaySummary(
    entries: List<LinkedInEditorialEntry>,
    today: LocalDate = LocalDate.now(LINKEDIN_BRAZIL_ZONE)
): LinkedInTodaySummary {
    val todayEntries = entries.filter { it.calendarDate == today && (it.task?.publication == true || it.item?.isPublishAction == true) }
    val nextScheduled = todayEntries
        .filter { it.isScheduled && (it.plannedAtSec ?: 0) >= Instant.now().epochSecond }
        .sortedBy { it.plannedAtSec ?: Long.MAX_VALUE }
        .firstOrNull()

    return LinkedInTodaySummary(
        date = today,
        totalCount = todayEntries.size,
        pendingReviewCount = todayEntries.count { it.isPendingReview },
        approvedCount = todayEntries.count { it.isApproved },
        scheduledCount = todayEntries.count { it.isScheduled },
        publishedConfirmedCount = todayEntries.count { it.isPublishedConfirmed },
        failedCount = todayEntries.count { it.isFailed },
        uncertainCount = todayEntries.count { it.isUncertain },
        nextScheduled = nextScheduled
    )
}

internal fun buildCalendarIndicatorsByDate(
    entries: List<LinkedInEditorialEntry>
): Map<LocalDate, LinkedInDayIndicators> {
    return entries
        .filter { it.calendarDate != null }
        .groupBy { it.calendarDate!! }
        .mapValues { (_, list) ->
            LinkedInDayIndicators(
                total = list.size,
                hasIssue = list.any { it.isFailed || it.isUncertain },
                hasPending = list.any { it.isPendingReview },
                hasPublished = list.any { it.isPublishedConfirmed },
                hasScheduledOrApproved = list.any { it.isScheduled || it.isApproved }
            )
        }
}

internal fun startOfSundayWeek(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))

internal fun weekDatesFrom(anchorDate: LocalDate): List<LocalDate> {
    val start = startOfSundayWeek(anchorDate)
    return (0L..6L).map { start.plusDays(it) }
}

internal fun monthGridDates(yearMonth: YearMonth): List<LocalDate?> {
    val firstDay = yearMonth.atDay(1)
    val leadingBlanks = firstDay.dayOfWeek.value % 7 // Sunday = 0, Monday = 1 ... Saturday = 6
    val daysInMonth = yearMonth.lengthOfMonth()
    val cells = mutableListOf<LocalDate?>()
    repeat(leadingBlanks) { cells += null }
    for (day in 1..daysInMonth) {
        cells += yearMonth.atDay(day)
    }
    while (cells.size % 7 != 0) {
        cells += null
    }
    return cells
}

internal fun LinkedInEditorialEntry.rescheduleAndStatusGuidance(): String = when {
    isUncertain ->
        "Confira o resultado no LinkedIn antes de qualquer nova ação. O app não reenvia a publicação automaticamente."
    isFailed ->
        "Publicação não concluída neste horário. Qualquer reagendamento exige nova aprovação pela solicitação original."
    isPublishedConfirmed && isRecovered ->
        "Publicação confirmada após nova aprovação em outro horário."
    isPublishedConfirmed ->
        resultText.ifBlank { "Publicação confirmada no servidor." }
    isRejectedOrCancelled ->
        reasonText.ifBlank { "Item recusado ou cancelado. Nenhuma publicação será feita." }
    isPendingReview ->
        "Prévia aguardando revisão. Abra a aprovação original para aprovar, pedir ajustes ou recusar."
    isApproved && isScheduled ->
        "Versão aprovada e programada para a janela prevista. Nenhuma ação pendente."
    isApproved ->
        "Versão aprovada, sem horário agendado na janela atual."
    isScheduled ->
        reasonText.ifBlank { "Horário previsto na agenda. A publicação só ocorre com prévia aprovada." }
    else ->
        "Acompanhe o estado desta ocorrência."
}

internal fun linkedInAuditEventsForItem(
    events: List<AuditEvent>,
    itemId: String?
): List<AuditEvent> {
    if (itemId.isNullOrBlank()) return emptyList()
    return events
        .filter { it.itemId == itemId }
        .sortedBy { it.createdAt }
}

internal fun formatAuditEventKind(kind: String): String = when (kind.lowercase(Locale.ROOT)) {
    "created" -> "Criada"
    "pending" -> "Enviada para revisão"
    "approved" -> "Aprovada"
    "rejected" -> "Recusada"
    "changes", "revised" -> "Ajustes solicitados"
    "reserved" -> "Execução reservada"
    "done" -> "Concluída"
    "failed" -> "Falhou"
    "uncertain" -> "Resultado incerto"
    "message" -> "Comentário"
    else -> kind
}
