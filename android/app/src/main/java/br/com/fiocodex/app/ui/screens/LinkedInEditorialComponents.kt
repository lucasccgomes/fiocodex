package br.com.fiocodex.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.com.fiocodex.app.R
import br.com.fiocodex.app.data.AuditEvent
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.data.loadPrivateImage
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioButtonStyle
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.PostPreviewCard
import br.com.fiocodex.app.ui.components.StatusBadge
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioPalette
import br.com.fiocodex.app.ui.theme.FioTheme
import coil.compose.SubcomposeAsyncImage
import java.time.LocalDate
import java.time.YearMonth

internal fun bucketColors(
    bucket: LinkedInEditorialBucket,
    p: FioPalette
): Triple<Color, Color, Color> = when (bucket) {
    LinkedInEditorialBucket.PENDING_REVIEW -> Triple(p.warn, p.warnBg, p.warnBorder)
    LinkedInEditorialBucket.APPROVED -> Triple(p.primary, p.primarySoft, p.primary)
    LinkedInEditorialBucket.UNSCHEDULED -> Triple(p.textSec,p.subtle,p.border)
    LinkedInEditorialBucket.SCHEDULED -> Triple(p.linkedin, p.primarySoft, p.borderStrong)
    LinkedInEditorialBucket.PUBLISHED_CONFIRMED -> Triple(p.ok, p.okBg, p.okBorder)
    LinkedInEditorialBucket.FAILED -> Triple(p.err, p.errBg, p.errBorder)
    LinkedInEditorialBucket.UNCERTAIN -> Triple(p.warn, p.warnBg, p.warnBorder)
    LinkedInEditorialBucket.REJECTED_CANCELLED -> Triple(p.err, p.errBg, p.errBorder)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LinkedInTodaySummaryCard(
    summary: LinkedInTodaySummary,
    scopeLabel: String,
    uiState: FioCodexUiState,
    onSelectFilter: (LinkedInStatusFilter) -> Unit,
    onOpenNext: ((LinkedInEditorialEntry) -> Unit)? = null
) {
    val p = FioTheme.palette
    FioCard(borderColor = p.borderStrong) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "RESUMO DE HOJE · ${summary.date.format(linkedInDayHeaderFormatter).uppercase(LINKEDIN_PT_BR)}",
                    color = p.linkedin,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = scopeLabel,
                    color = p.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
            }
            StatusBadge(
                label = "${summary.totalCount} hoje",
                textColor = p.primary,
                backgroundColor = p.primarySoft
            )
        }

        when {
            uiState.isOffline -> Text(
                text = "Sem conexão: exibindo dados em cache. Decisões estão bloqueadas.",
                color = p.warn,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            !uiState.appState.scheduleOnline -> Text(
                text = "Agenda parcial: sem atualização recente do monitor.",
                color = p.warn,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
            uiState.appState.linuxOffline -> Text(
                text = "Linux indisponível no momento. Aguardando reconexão para execuções.",
                color = p.warn,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryMetricPill(
                label = "Para aprovar",
                count = summary.pendingReviewCount,
                color = p.warn,
                bg = p.warnBg,
                onClick = { onSelectFilter(LinkedInStatusFilter.PENDING_REVIEW) }
            )
            SummaryMetricPill(
                label = "Aprovadas",
                count = summary.approvedCount,
                color = p.primary,
                bg = p.primarySoft,
                onClick = { onSelectFilter(LinkedInStatusFilter.APPROVED) }
            )
            SummaryMetricPill(
                label = "Agendadas",
                count = summary.scheduledCount,
                color = p.linkedin,
                bg = p.subtle,
                onClick = { onSelectFilter(LinkedInStatusFilter.SCHEDULED) }
            )
            SummaryMetricPill(
                label = "Publicadas",
                count = summary.publishedConfirmedCount,
                color = p.ok,
                bg = p.okBg,
                onClick = { onSelectFilter(LinkedInStatusFilter.PUBLISHED_CONFIRMED) }
            )
            SummaryMetricPill(
                label = "Falhas",
                count = summary.failedCount,
                color = p.err,
                bg = p.errBg,
                onClick = { onSelectFilter(LinkedInStatusFilter.FAILED) }
            )
            SummaryMetricPill(
                label = "Incertezas",
                count = summary.uncertainCount,
                color = p.warn,
                bg = p.warnBg,
                onClick = { onSelectFilter(LinkedInStatusFilter.UNCERTAIN) }
            )
        }

        val next = summary.nextScheduled
        if (next != null) {
            val plannedClock = formatTimeBrazil(next.plannedAtSec) ?: "Horário não informado"
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (onOpenNext != null) {
                            Modifier.clickable(role = Role.Button) { onOpenNext(next) }
                        } else {
                            Modifier
                        }
                    ),
                shape = RoundedCornerShape(10.dp),
                color = p.subtle,
                border = BorderStroke(1.dp, p.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Próxima prevista · $plannedClock (Brasília)",
                            color = p.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = next.title,
                            color = p.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${next.subcategory.ifBlank { "Sem categoria" }} · Aprovação: ${next.approvalLabel}",
                            color = p.textSec,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Nenhuma publicação programada restante para hoje neste filtro.",
                color = p.textSec,
                fontSize = 12.sp
            )
        }

        if (summary.failedCount > 0 || summary.uncertainCount > 0) {
            Text(
                text = "Atenção hoje: ${summary.failedCount} falha(s) e ${summary.uncertainCount} incerteza(s). Confira detalhes antes de qualquer nova ação.",
                color = p.err,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun SummaryMetricPill(
    label: String,
    count: Int,
    color: Color,
    bg: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = count.toString(),
            color = color,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (count==1) label.removeSuffix("s") else label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
internal fun LinkedInCalendarCard(
    mode: LinkedInCalendarMode,
    onModeChange: (LinkedInCalendarMode) -> Unit,
    selectedDate: LocalDate,
    today: LocalDate,
    indicatorsByDate: Map<LocalDate, LinkedInDayIndicators>,
    onSelectDate: (LocalDate) -> Unit,
    onPreviousPeriod: () -> Unit,
    onNextPeriod: () -> Unit,
    onJumpToday: () -> Unit
) {
    val p = FioTheme.palette
    val weekDays = weekDatesFrom(selectedDate)
    val yearMonth = YearMonth.from(selectedDate)
    val periodTitle = when (mode) {
        LinkedInCalendarMode.WEEK -> {
            val start = weekDays.first()
            val end = weekDays.last()
            "${start.format(linkedInShortDayFormatter)} – ${end.format(linkedInShortDayFormatter)}"
        }
        LinkedInCalendarMode.MONTH -> {
            yearMonth.format(linkedInMonthYearFormatter)
                .replaceFirstChar { it.titlecase(LINKEDIN_PT_BR) }
        }
    }

    FioCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LinkedInCalendarMode.entries.forEach { option ->
                    FilterChipPill(
                        label = option.label,
                        selected = mode == option,
                        onClick = { onModeChange(option) }
                    )
                }
            }
            TextButton(onClick = onJumpToday) {
                Text(
                    text = "Hoje",
                    color = p.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarNavButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = if (mode == LinkedInCalendarMode.WEEK) "Semana anterior" else "Mês anterior",
                onClick = onPreviousPeriod
            )
            Text(
                text = periodTitle,
                color = p.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            CalendarNavButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = if (mode == LinkedInCalendarMode.WEEK) "Próxima semana" else "Próximo mês",
                onClick = onNextPeriod
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sáb").forEach { dayName ->
                Text(
                    text = dayName,
                    color = p.textTri,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (mode == LinkedInCalendarMode.WEEK) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekDays.forEach { date ->
                    CalendarDayCell(
                        date = date,
                        isSelected = date == selectedDate,
                        isToday = date == today,
                        indicators = indicatorsByDate[date],
                        onClick = { onSelectDate(date) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            val cells = monthGridDates(yearMonth)
            val rows = cells.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        weekRow.forEach { date ->
                            if (date == null) {
                                Spacer(modifier = Modifier.weight(1f).height(44.dp))
                            } else {
                                CalendarDayCell(
                                    date = date,
                                    isSelected = date == selectedDate,
                                    isToday = date == today,
                                    indicators = indicatorsByDate[date],
                                    onClick = { onSelectDate(date) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalendarLegendDot(color = p.warn, label = "Aprovar")
            CalendarLegendDot(color = p.primary, label = "Agend./Aprov.")
            CalendarLegendDot(color = p.ok, label = "Publicada")
            CalendarLegendDot(color = p.err, label = "Falha/Incerto")
        }
    }
}

@Composable
private fun CalendarNavButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val p = FioTheme.palette
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = p.subtle,
        border = BorderStroke(1.dp, p.border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = p.text,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    indicators: LinkedInDayIndicators?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = FioTheme.palette
    val shape = RoundedCornerShape(10.dp)
    val bg = when {
        isSelected -> p.primarySoft
        indicators != null -> p.subtle
        else -> Color.Transparent
    }
    val borderColor = when {
        isSelected -> p.primary
        isToday -> p.primary.copy(alpha = 0.65f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, shape)
                } else {
                    Modifier
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = date.dayOfMonth.toString(),
            color = when {
                isSelected -> p.primary
                isToday -> p.text
                else -> p.textSec
            },
            fontSize = 12.sp,
            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (indicators != null) {
                if (indicators.hasIssue) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(p.err))
                }
                if (indicators.hasPending) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(p.warn))
                }
                if (indicators.hasPublished) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(p.ok))
                }
                if (indicators.hasScheduledOrApproved && !indicators.hasPublished && !indicators.hasIssue) {
                    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(p.primary))
                }
            } else {
                Spacer(modifier = Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun CalendarLegendDot(color: Color, label: String) {
    val p = FioTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(text = label, color = p.textTri, fontSize = 10.sp)
    }
}

@Composable
internal fun LinkedInEditorialEntryCard(
    entry: LinkedInEditorialEntry,
    onOpenDetails: () -> Unit,
    onOpenItem: (WorkItem) -> Unit
) {
    val p = FioTheme.palette
    val (accent, accentSoft, accentBorder) = subcategoryAccent(
        entry.subcategory.ifBlank { "LinkedIn" },
        "LinkedIn",
        p
    )
    val (stColor, stBg, stBorder) = bucketColors(entry.primaryBucket, p)

    val cardBorder = when (entry.primaryBucket) {
        LinkedInEditorialBucket.FAILED -> p.errBorder
        LinkedInEditorialBucket.UNCERTAIN -> p.warnBorder
        LinkedInEditorialBucket.PUBLISHED_CONFIRMED -> p.okBorder
        else -> p.border
    }

    FioCard(borderColor = cardBorder, onClick = onOpenDetails) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val catHeader = buildString {
                append(entry.subcategory.ifBlank { "SEM CATEGORIA" }.uppercase(LINKEDIN_PT_BR))
                entry.item?.versionLabel?.let { append(" · $it") }
            }
            Text(
                text = catHeader,
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(6.dp))
            StatusBadge(
                label = entry.statusLabel,
                textColor = stColor,
                backgroundColor = stBg,
                borderColor = stBorder
            )
        }

        Text(
            text = entry.title,
            color = p.text,
            style = MaterialTheme.typography.titleSmall
        )

        val previewText = entry.item?.body?.trim()?.takeIf { it.isNotBlank() }
            ?: entry.resultText.takeIf { it.isNotBlank() }
            ?: entry.summaryText.takeIf { it.isNotBlank() }

        if (!previewText.isNullOrBlank()) {
            Text(
                text = previewText,
                color = p.textSec,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        val firstMedia = entry.item?.media?.firstOrNull()
        if (firstMedia != null) {
            LinkedInCompactPreviewMedia(
                mediaUrl = firstMedia,
                mediaCount = entry.item.media.size,
                accentColor = accent,
                accentSoft = accentSoft,
                accentBorder = accentBorder
            )
        }

        // Predicted vs real times
        val plannedFormatted = formatDateTimeBrazil(entry.plannedAtSec)
        val startedFormatted = formatDateTimeBrazil(entry.startedAtSec)
        val finishedFormatted = formatDateTimeBrazil(entry.finishedAtSec)
        val replacementFormatted = formatDateTimeBrazil(entry.replacementAtSec)

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (plannedFormatted != null) {
                Text(
                    text = "Previsto · $plannedFormatted" +
                        (formatTimeBrazil(entry.deadlineAtSec)?.let { " (prazo $it)" } ?: ""),
                    color = p.textSec,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (replacementFormatted != null) {
                Text(
                    text = "Novo horário · $replacementFormatted",
                    color = p.primary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            val realLine = when {
                finishedFormatted != null -> "Real · concluído em $finishedFormatted"
                startedFormatted != null -> "Real · iniciado em $startedFormatted"
                entry.plannedAtSec != null -> "Real · ainda não registrado"
                else -> null
            }
            if (realLine != null) {
                Text(
                    text = realLine,
                    color = if (finishedFormatted != null) p.ok else p.textTri,
                    fontSize = 11.sp
                )
            }
        }

        Text(
            text = "Aprovação · ${entry.approvalLabel}" +
                (entry.item?.shortDigest?.takeIf { it.isNotBlank() }?.let { " · Hash $it" } ?: "") +
                (if (entry.isRecovered) " · Recuperada" else ""),
            color = p.textTri,
            fontSize = 11.sp
        )

        if (entry.reasonText.isNotBlank()) {
            Text(
                text = entry.reasonText,
                color = if (entry.isFailed || entry.isUncertain) p.err else p.textSec,
                fontSize = 11.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Detalhes →",
                color = p.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (entry.safePublishedUrl != null) {
                    LinkedInSafePostLinkButton(
                        safeUrl = entry.safePublishedUrl,
                        compact = true
                    )
                }
                if (entry.item != null) {
                    TextButton(onClick = { onOpenItem(entry.item) }) {
                        Text(
                            text = when {
                                entry.item.canDecide -> "Revisar prévia →"
                                entry.isFailed || entry.isUncertain -> "Aprovação original →"
                                else -> "Abrir recibo →"
                            },
                            color = p.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkedInCompactPreviewMedia(
    mediaUrl: String,
    mediaCount: Int,
    accentColor: Color,
    accentSoft: Color,
    accentBorder: Color
) {
    val p = FioTheme.palette
    val context = LocalContext.current.applicationContext
    val model: Any? = when {
        mediaUrl.startsWith("fio:sha256:") -> key(mediaUrl) {
            produceState<Any?>(null) {
                value = try {
                    loadPrivateImage(context, mediaUrl)
                } catch (_: Exception) {
                    null
                }
            }.value
        }
        mediaUrl.startsWith("https://demo.codex.local.example/media/") -> R.drawable.ic_launcher
        else -> null
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = accentSoft,
        border = BorderStroke(1.dp, accentBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = "Miniatura da prévia",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.surface),
                error = {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(p.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = p.textTri,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mediaCount == 1) "1 imagem na prévia" else "$mediaCount imagens na prévia",
                    color = accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Toque em Detalhes ou Revisar para conferir mídia e texto completos.",
                    color = p.textSec,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun LinkedInSafePostLinkButton(
    safeUrl: String,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val p = FioTheme.palette
    TextButton(
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
            }
        }
    ) {
        Icon(
            imageVector = Icons.Rounded.Link,
            contentDescription = null,
            tint = p.ok,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (compact) "LinkedIn ↗" else "Abrir publicação confirmada no LinkedIn ↗",
            color = p.ok,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun LinkedInEditorialDetailDialog(
    entry: LinkedInEditorialEntry,
    events: List<AuditEvent>,
    onOpenItem: (WorkItem) -> Unit,
    onDismiss: () -> Unit
) {
    val p = FioTheme.palette
    val (stColor, stBg, stBorder) = bucketColors(entry.primaryBucket, p)
    val itemEvents = linkedInAuditEventsForItem(events, entry.item?.id)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusBadge(
                        label = entry.statusLabel,
                        textColor = stColor,
                        backgroundColor = stBg,
                        borderColor = stBorder
                    )
                    Text(
                        text = entry.subcategory.ifBlank { "Sem categoria" },
                        color = p.textSec,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = entry.title,
                        color = p.text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val metaParts = buildList {
                        entry.item?.versionLabel?.takeIf { it.isNotBlank() }?.let { add(it) }
                        entry.item?.shortDigest?.takeIf { it.isNotBlank() }?.let { add("Hash $it") }
                        entry.item?.model?.takeIf { it.isNotBlank() }?.let { add(it) }
                        entry.task?.environment?.takeIf { it.isNotBlank() }?.let { add(it) }
                        entry.task?.recurrence?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    if (metaParts.isNotEmpty()) {
                        Text(
                            text = metaParts.joinToString(" · "),
                            color = p.textSec,
                            fontSize = 12.sp
                        )
                    }

                    // Predicted and real timestamps
                    FioCard(backgroundColor = p.subtle) {
                        Text(
                            text = "HORÁRIOS PREVISTOS E REAIS (BRASÍLIA)",
                            color = p.primary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val planned = formatDateTimeSecBrazil(entry.plannedAtSec)
                        val deadline = formatDateTimeSecBrazil(entry.deadlineAtSec)
                        val replacement = formatDateTimeSecBrazil(entry.replacementAtSec)
                        val started = formatDateTimeSecBrazil(entry.startedAtSec)
                        val finished = formatDateTimeSecBrazil(entry.finishedAtSec)
                        val duration = formatDurationSeconds(entry.startedAtSec, entry.finishedAtSec)

                        Text(
                            text = "Previsto: ${planned ?: "Não agendado nesta janela"}",
                            color = p.text,
                            fontSize = 12.5.sp
                        )
                        if (deadline != null) {
                            Text(
                                text = "Prazo limite: $deadline",
                                color = p.textSec,
                                fontSize = 12.sp
                            )
                        }
                        if (replacement != null) {
                            Text(
                                text = "Novo horário autorizado: $replacement",
                                color = p.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (started != null) {
                            Text(
                                text = "Início real: $started",
                                color = p.text,
                                fontSize = 12.5.sp
                            )
                        }
                        if (finished != null) {
                            Text(
                                text = "Fim real: $finished",
                                color = p.ok,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (duration != null) {
                            Text(
                                text = "Duração registrada: $duration",
                                color = p.textSec,
                                fontSize = 12.sp
                            )
                        }
                        if (started == null && finished == null) {
                            Text(
                                text = "Horário real: ainda não registrado",
                                color = p.textTri,
                                fontSize = 12.sp
                            )
                        }
                        if (entry.isRecovered) {
                            Text(
                                text = "Recuperada após nova aprovação em outro horário.",
                                color = p.ok,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Approval, status & rescheduling guidance (without creating new actions)
                    FioCard(
                        backgroundColor = when {
                            entry.isUncertain -> p.warnBg
                            entry.isFailed -> p.errBg
                            entry.isPublishedConfirmed -> p.okBg
                            else -> p.surface
                        },
                        borderColor = when {
                            entry.isUncertain -> p.warnBorder
                            entry.isFailed -> p.errBorder
                            entry.isPublishedConfirmed -> p.okBorder
                            else -> p.border
                        }
                    ) {
                        Text(
                            text = "APROVAÇÃO E ORIENTAÇÃO",
                            color = stColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aprovação: ${entry.approvalLabel}",
                            color = p.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (entry.summaryText.isNotBlank()) {
                            Text(
                                text = entry.summaryText,
                                color = p.textSec,
                                fontSize = 12.sp
                            )
                        }
                        if (entry.reasonText.isNotBlank()) {
                            Text(
                                text = entry.reasonText,
                                color = p.text,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = entry.rescheduleAndStatusGuidance(),
                            color = p.text,
                            fontSize = 12.sp
                        )
                        if (entry.safePublishedUrl != null) {
                            LinkedInSafePostLinkButton(
                                safeUrl = entry.safePublishedUrl,
                                compact = false
                            )
                        } else if (entry.isPublishedConfirmed) {
                            Text(
                                text = "Link público do LinkedIn não informado pelo servidor.",
                                color = p.textSec,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    // Full preview (images + text) when WorkItem exists
                    if (entry.item != null) {
                        Text(
                            text = "Prévia da publicação",
                            color = p.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        PostPreviewCard(
                            item = entry.item,
                            locked = entry.isApproved || entry.isPublishedConfirmed
                        )
                    } else {
                        FioCard {
                            Text(
                                text = "Prévia indisponível",
                                color = p.text,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Nenhuma prévia (texto ou imagem) foi vinculada a esta ocorrência até o momento.",
                                color = p.textSec,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Audit history
                    if (itemEvents.isNotEmpty()) {
                        HorizontalDivider(color = p.border)
                        Text(
                            text = "Histórico de auditoria",
                            color = p.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            itemEvents.forEach { ev ->
                                val stamp = parseIsoToBrazil(ev.createdAt)
                                    ?.format(linkedInDateTimeSecFormatter)
                                    ?: "Sem horário"
                                val versionNote = ev.version?.let { " (v$it)" } ?: ""
                                Text(
                                    text = "$stamp · ${formatAuditEventKind(ev.kind)}$versionNote",
                                    color = p.textSec,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = p.border)

                // Actions: ONLY open original approval item via onOpenItem (never create new actions or publish)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (entry.item != null) {
                        FioButton(
                            text = when {
                                entry.item.canDecide -> "Revisar prévia na aprovação original →"
                                entry.isFailed || entry.isUncertain -> "Abrir aprovação original (reagendamento)"
                                else -> "Abrir aprovação original / recibo →"
                            },
                            onClick = {
                                onDismiss()
                                onOpenItem(entry.item)
                            },
                            style = if (entry.item.canDecide) FioButtonStyle.PRIMARY else FioButtonStyle.SECONDARY,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else if (entry.isFailed || entry.isUncertain) {
                        Text(
                            text = "Nenhuma aprovação original vinculada a esta ocorrência. Nenhuma nova ação foi criada.",
                            color = p.textSec,
                            fontSize = 11.5.sp
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Fechar", color = p.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
