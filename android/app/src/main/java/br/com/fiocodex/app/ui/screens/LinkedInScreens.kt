package br.com.fiocodex.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.ui.components.DemandCard
import br.com.fiocodex.app.ui.components.FilterChipPill
import br.com.fiocodex.app.ui.components.FioButton
import br.com.fiocodex.app.ui.components.FioCard
import br.com.fiocodex.app.ui.components.subcategoryAccent
import br.com.fiocodex.app.ui.state.FioCodexUiState
import br.com.fiocodex.app.ui.theme.FioTheme
import java.time.LocalDate

@Composable
fun LinkedInHubScreen(
    uiState: FioCodexUiState,
    onOpenSubcategory: (String) -> Unit,
    onOpenItem: (WorkItem) -> Unit,
    onNewRequest: (subcategory: String) -> Unit
) {
    val p = FioTheme.palette
    val today = remember { LocalDate.now(LINKEDIN_BRAZIL_ZONE) }
    val allEntries = remember(uiState.appState, uiState.uncertainItemIds) {
        buildLinkedInEditorialEntries(uiState)
    }
    val subcategories = remember(uiState.appState.categories, uiState.appState.items, uiState.appState.tasks) {
        collectLinkedInSubcategories(uiState)
    }
    val linkedInItemIds = remember(uiState.appState.items) {
        uiState.appState.items
            .filter { it.category.equals("LinkedIn", ignoreCase = true) }
            .map { it.id }
            .toSet()
    }

    var selectedCategory by rememberSaveable { mutableStateOf("Todas") }
    var activeViewName by rememberSaveable { mutableStateOf(LinkedInHubView.OVERVIEW.name) }
    var statusFilterName by rememberSaveable { mutableStateOf(LinkedInStatusFilter.ALL.name) }
    var query by rememberSaveable { mutableStateOf("") }
    var calendarModeName by rememberSaveable { mutableStateOf(LinkedInCalendarMode.WEEK.name) }
    var selectedDateIso by rememberSaveable { mutableStateOf(today.toString()) }
    var selectedEntryKey by rememberSaveable { mutableStateOf<String?>(null) }

    val activeView = runCatching { LinkedInHubView.valueOf(activeViewName) }
        .getOrDefault(LinkedInHubView.OVERVIEW)
    val statusFilter = runCatching { LinkedInStatusFilter.valueOf(statusFilterName) }
        .getOrDefault(LinkedInStatusFilter.ALL)
    val calendarMode = runCatching { LinkedInCalendarMode.valueOf(calendarModeName) }
        .getOrDefault(LinkedInCalendarMode.WEEK)
    val selectedDate = runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)

    val categoryEntries = remember(allEntries, selectedCategory) {
        allEntries.filter { it.matchesCategory(selectedCategory) }
    }
    val searchedEntries = remember(categoryEntries, query) {
        categoryEntries.filter { it.matchesQuery(query) }
    }
    val filteredEntries = remember(searchedEntries, statusFilter) {
        searchedEntries.filter { it.matchesStatusFilter(statusFilter) }
    }
    val todaySummary = remember(categoryEntries, today) {
        computeLinkedInTodaySummary(categoryEntries, today)
    }
    val calendarIndicators = remember(filteredEntries) {
        buildCalendarIndicatorsByDate(filteredEntries)
    }

    selectedEntryKey?.let { key ->
        val entry = allEntries.firstOrNull { it.key == key }
        if (entry != null) {
            LinkedInEditorialDetailDialog(
                entry = entry,
                events = uiState.appState.events,
                onOpenItem = onOpenItem,
                onDismiss = { selectedEntryKey = null }
            )
        } else {
            AlertDialog(
                onDismissRequest = { selectedEntryKey = null },
                title = { Text("Central atualizada") },
                text = { Text("Esta ocorrência não está mais disponível no estado atual.") },
                confirmButton = {
                    TextButton(onClick = { selectedEntryKey = null }) {
                        Text("Fechar", color = p.primary)
                    }
                }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Today summary
        item(key = "today-summary") {
            LinkedInTodaySummaryCard(
                summary = todaySummary,
                scopeLabel = if (selectedCategory == "Todas") {
                    "Central editorial LinkedIn"
                } else {
                    "LinkedIn · $selectedCategory"
                },
                uiState = uiState,
                onSelectFilter = { targetFilter ->
                    statusFilterName = targetFilter.name
                    activeViewName = LinkedInHubView.OVERVIEW.name
                },
                onOpenNext = { next -> selectedEntryKey = next.key }
            )
        }

        // 2. Category filter
        item(key = "category-filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChipPill(
                        label = "Todas (${allEntries.size})",
                        selected = selectedCategory == "Todas",
                        onClick = { selectedCategory = "Todas" }
                    )
                }
                items(subcategories, key = { "cat-$it" }) { sub ->
                    val count = allEntries.count { it.matchesCategory(sub) }
                    FilterChipPill(
                        label = "$sub ($count)",
                        selected = selectedCategory.equals(sub, ignoreCase = true),
                        onClick = { selectedCategory = sub }
                    )
                }
            }
        }

        // 3. Search input
        item(key = "search-bar") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar título, texto, categoria, status, resultado ou hash...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = p.textSec
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Limpar busca",
                                tint = p.textSec
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. Hub view tabs (Visão geral / Calendário / Histórico)
        item(key = "view-tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LinkedInHubView.entries, key = { it.name }) { tab ->
                    FilterChipPill(
                        label = tab.label,
                        selected = activeView == tab,
                        onClick = { activeViewName = tab.name }
                    )
                }
            }
        }

        // 5. Status separation chips
        item(key = "status-filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LinkedInStatusFilter.entries, key = { it.name }) { filter ->
                    val count = searchedEntries.count { it.matchesStatusFilter(filter) }
                    FilterChipPill(
                        label = "${filter.label} ($count)",
                        selected = statusFilter == filter,
                        onClick = { statusFilterName = filter.name }
                    )
                }
            }
        }

        when (activeView) {
            LinkedInHubView.OVERVIEW -> {
                if (statusFilter != LinkedInStatusFilter.ALL || query.isNotBlank()) {
                    item(key = "filtered-header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${statusFilter.label} (${filteredEntries.size})",
                                color = p.text,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.semantics { heading() }
                            )
                            TextButton(
                                onClick = {
                                    statusFilterName = LinkedInStatusFilter.ALL.name
                                    query = ""
                                }
                            ) {
                                Text("Limpar filtros", color = p.primary, fontSize = 12.sp)
                            }
                        }
                    }
                    if (filteredEntries.isEmpty()) {
                        item(key = "filtered-empty") {
                            FioCard {
                                Text(
                                    text = "Nenhuma publicação ou ocorrência encontrada para os filtros aplicados.",
                                    color = p.textSec,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    } else {
                        items(filteredEntries.sortedBy { it.plannedAtSec ?: Long.MAX_VALUE }, key = { "flt-${it.key}" }) { entry ->
                            LinkedInEditorialEntryCard(
                                entry = entry,
                                onOpenDetails = { selectedEntryKey = entry.key },
                                onOpenItem = onOpenItem
                            )
                        }
                    }
                } else {
                    val orderedBuckets = listOf(
                        LinkedInEditorialBucket.UNCERTAIN to "Incertezas — conferir destino antes de agir",
                        LinkedInEditorialBucket.FAILED to "Falhas e prazos perdidos",
                        LinkedInEditorialBucket.PENDING_REVIEW to "Prévias aguardando aprovação",
                        LinkedInEditorialBucket.UNSCHEDULED to "Pautas sem horário",
                        LinkedInEditorialBucket.SCHEDULED to "Agendadas na janela",
                        LinkedInEditorialBucket.APPROVED to "Aprovadas (prontas para publicação)",
                        LinkedInEditorialBucket.PUBLISHED_CONFIRMED to "Publicadas",
                        LinkedInEditorialBucket.REJECTED_CANCELLED to "Recusadas e canceladas"
                    )

                    if (categoryEntries.isEmpty()) {
                        item(key = "overview-empty") {
                            FioCard {
                                Text(
                                    text = "Nenhuma publicação ou agendamento LinkedIn registrado no momento.",
                                    color = p.textSec,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    } else {
                        orderedBuckets.forEach { (bucket, sectionTitle) ->
                            val bucketEntries = categoryEntries
                                .filter { it.primaryBucket == bucket }
                                .filter { it.task?.approval != "required" || it.calendarDate == today || it.isFailed || it.isUncertain }
                                .let { list ->
                                    if (bucket == LinkedInEditorialBucket.SCHEDULED || bucket == LinkedInEditorialBucket.APPROVED) {
                                        list.sortedBy { it.plannedAtSec ?: Long.MAX_VALUE }
                                    } else {
                                        list
                                    }
                                }

                            if (bucketEntries.isNotEmpty()) {
                                item(key = "section-${bucket.name}") {
                                    Text(
                                        text = "$sectionTitle (${bucketEntries.size})",
                                        color = p.text,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                }
                                items(bucketEntries, key = { "ov-${it.key}" }) { entry ->
                                    LinkedInEditorialEntryCard(
                                        entry = entry,
                                        onOpenDetails = { selectedEntryKey = entry.key },
                                        onOpenItem = onOpenItem
                                    )
                                }
                            }
                        }
                    }

                    // Isolated subcategories quick access (preserves onOpenSubcategory callback)
                    item(key = "subcategories-header") {
                        Text(
                            text = "Fluxos por subcategoria",
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    items(subcategories, key = { "sub-card-$it" }) { sub ->
                        val subEntries = allEntries.filter { it.matchesCategory(sub) }
                        val pendingCount = subEntries.count { it.isPendingReview }
                        val confirmedCount = subEntries.count { it.isPublishedConfirmed }
                        val (accent, _, _) = subcategoryAccent(sub, "LinkedIn", p)
                        DemandCard(
                            categoryLabel = "SUBCATEGORIA · ${sub.uppercase(LINKEDIN_PT_BR)}",
                            categoryColor = accent,
                            borderColor = accent,
                            statusLabel = if (pendingCount > 0) "$pendingCount p/ aprovar" else "Em dia",
                            statusColor = if (pendingCount > 0) p.warn else p.ok,
                            statusBg = if (pendingCount > 0) p.warnBg else p.okBg,
                            title = sub,
                            excerpt = if (sub.equals("Syncra Web", ignoreCase = true)) {
                                "Posts de produto, lançamentos e casos práticos. Fluxo editorial isolado."
                            } else if (sub.equals("Dia a Dia", ignoreCase = true)) {
                                "Bastidores de engenharia e rotina com Codex. Fluxo independente."
                            } else {
                                "Fluxo editorial isolado da subcategoria $sub."
                            },
                            meta = "${subEntries.size} registro(s) · $confirmedCount publicada(s) confirmada(s)",
                            cta = "Abrir $sub →",
                            onClick = { onOpenSubcategory(sub) }
                        )
                    }
                }
            }

            LinkedInHubView.CALENDAR -> {
                item(key = "calendar-card") {
                    LinkedInCalendarCard(
                        mode = calendarMode,
                        onModeChange = { calendarModeName = it.name },
                        selectedDate = selectedDate,
                        today = today,
                        indicatorsByDate = calendarIndicators,
                        onSelectDate = { selectedDateIso = it.toString() },
                        onPreviousPeriod = {
                            val next = when (calendarMode) {
                                LinkedInCalendarMode.WEEK -> selectedDate.minusWeeks(1)
                                LinkedInCalendarMode.MONTH -> selectedDate.minusMonths(1)
                            }
                            selectedDateIso = next.toString()
                        },
                        onNextPeriod = {
                            val next = when (calendarMode) {
                                LinkedInCalendarMode.WEEK -> selectedDate.plusWeeks(1)
                                LinkedInCalendarMode.MONTH -> selectedDate.plusMonths(1)
                            }
                            selectedDateIso = next.toString()
                        },
                        onJumpToday = { selectedDateIso = today.toString() }
                    )
                }

                val dayEntries = filteredEntries
                    .filter { it.calendarDate == selectedDate }
                    .sortedBy { it.plannedAtSec ?: it.sortEpochSec ?: Long.MAX_VALUE }

                item(key = "calendar-day-header") {
                    Text(
                        text = "${selectedDate.format(linkedInDayHeaderFormatter).replaceFirstChar { it.titlecase(LINKEDIN_PT_BR) }} · ${dayEntries.size} ocorrência(s)",
                        color = p.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                if (dayEntries.isEmpty()) {
                    item(key = "calendar-day-empty") {
                        FioCard {
                            Text(
                                text = "Nenhuma ocorrência LinkedIn registrada para esta data.",
                                color = p.textSec,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    items(dayEntries, key = { "cal-${it.key}" }) { entry ->
                        LinkedInEditorialEntryCard(
                            entry = entry,
                            onOpenDetails = { selectedEntryKey = entry.key },
                            onOpenItem = onOpenItem
                        )
                    }
                }
            }

            LinkedInHubView.HISTORY -> {
                val historyEntries = if (statusFilter == LinkedInStatusFilter.ALL && query.isBlank()) {
                    filteredEntries.filter {
                        it.isPublishedConfirmed || it.isFailed || it.isUncertain || it.isRejectedOrCancelled ||
                            (it.calendarDate != null && it.calendarDate.isBefore(today))
                    }
                } else {
                    filteredEntries
                }.sortedByDescending { it.finishedAtSec ?: it.sortEpochSec ?: Long.MIN_VALUE }

                item(key = "history-header") {
                    Text(
                        text = "Histórico editorial (${historyEntries.size})",
                        color = p.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() }
                    )
                }

                if (historyEntries.isEmpty()) {
                    item(key = "history-empty") {
                        FioCard {
                            Text(
                                text = "Nenhum registro histórico encontrado para este filtro.",
                                color = p.textSec,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    items(historyEntries, key = { "hist-${it.key}" }) { entry ->
                        LinkedInEditorialEntryCard(
                            entry = entry,
                            onOpenDetails = { selectedEntryKey = entry.key },
                            onOpenItem = onOpenItem
                        )
                    }
                }

                val linkedInAuditEvents = uiState.appState.events
                    .filter { ev ->
                        ev.itemId != null && ev.itemId in linkedInItemIds &&
                            (query.isBlank() ||
                                ev.kind.contains(query.trim(), ignoreCase = true) ||
                                ev.itemId.contains(query.trim(), ignoreCase = true))
                    }
                    .sortedByDescending { it.createdAt }
                    .take(20)

                if (linkedInAuditEvents.isNotEmpty()) {
                    item(key = "history-audit-header") {
                        Text(
                            text = "Eventos de auditoria LinkedIn",
                            color = p.text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                    items(linkedInAuditEvents, key = { "ev-${it.id}" }) { ev ->
                        val stamp = parseIsoToBrazil(ev.createdAt)
                            ?.format(linkedInDateTimeSecFormatter)
                            ?: ev.createdAt
                        val itemTitle = uiState.appState.items
                            .firstOrNull { it.id == ev.itemId }
                            ?.title
                            ?.takeIf { it.isNotBlank() }
                        FioCard {
                            Text(
                                text = "${formatAuditEventKind(ev.kind)}" +
                                    (ev.version?.let { " · v$it" } ?: ""),
                                color = p.text,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (itemTitle != null) {
                                Text(
                                    text = itemTitle,
                                    color = p.textSec,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = stamp,
                                color = p.textTri,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Preserve new request callback
        item(key = "new-request-cta") {
            val targetSubcategory = if (selectedCategory != "Todas") {
                selectedCategory
            } else {
                subcategories.first()
            }
            FioButton(
                text = "+ Nova pauta LinkedIn",
                onClick = { onNewRequest(targetSubcategory) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun LinkedInSubcategoryScreen(
    subcategory: String,
    uiState: FioCodexUiState,
    onOpenItem: (WorkItem) -> Unit,
    onNewRequest: () -> Unit
) {
    val p = FioTheme.palette
    val today = remember { LocalDate.now(LINKEDIN_BRAZIL_ZONE) }
    val (accent, accentSoft, accentBorder) = subcategoryAccent(subcategory, "LinkedIn", p)

    val subEntries = remember(uiState.appState, uiState.uncertainItemIds, subcategory) {
        buildLinkedInEditorialEntries(uiState).filter { it.matchesCategory(subcategory) }
    }

    var activeViewName by rememberSaveable(subcategory) { mutableStateOf(LinkedInHubView.OVERVIEW.name) }
    var statusFilterName by rememberSaveable(subcategory) { mutableStateOf(LinkedInStatusFilter.ALL.name) }
    var query by rememberSaveable(subcategory) { mutableStateOf("") }
    var calendarModeName by rememberSaveable(subcategory) { mutableStateOf(LinkedInCalendarMode.WEEK.name) }
    var selectedDateIso by rememberSaveable(subcategory) { mutableStateOf(today.toString()) }
    var selectedEntryKey by rememberSaveable(subcategory) { mutableStateOf<String?>(null) }

    val activeView = runCatching { LinkedInHubView.valueOf(activeViewName) }
        .getOrDefault(LinkedInHubView.OVERVIEW)
    val statusFilter = runCatching { LinkedInStatusFilter.valueOf(statusFilterName) }
        .getOrDefault(LinkedInStatusFilter.ALL)
    val calendarMode = runCatching { LinkedInCalendarMode.valueOf(calendarModeName) }
        .getOrDefault(LinkedInCalendarMode.WEEK)
    val selectedDate = runCatching { LocalDate.parse(selectedDateIso) }.getOrDefault(today)

    val searchedEntries = remember(subEntries, query) {
        subEntries.filter { it.matchesQuery(query) }
    }
    val filteredEntries = remember(searchedEntries, statusFilter) {
        searchedEntries.filter { it.matchesStatusFilter(statusFilter) }
    }
    val todaySummary = remember(subEntries, today) {
        computeLinkedInTodaySummary(subEntries, today)
    }
    val calendarIndicators = remember(filteredEntries) {
        buildCalendarIndicatorsByDate(filteredEntries)
    }

    selectedEntryKey?.let { key ->
        val entry = subEntries.firstOrNull { it.key == key }
        if (entry != null) {
            LinkedInEditorialDetailDialog(
                entry = entry,
                events = uiState.appState.events,
                onOpenItem = onOpenItem,
                onDismiss = { selectedEntryKey = null }
            )
        } else {
            selectedEntryKey = null
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "sub-banner") {
            FioCard(backgroundColor = accentSoft, borderColor = accentBorder) {
                Text(
                    text = "Fluxo exclusivo $subcategory",
                    color = accent,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Prévias, agendamentos, publicações confirmadas e recibos isolados nesta subcategoria.",
                    color = p.text,
                    fontSize = 12.sp
                )
            }
        }

        item(key = "sub-today-summary") {
            LinkedInTodaySummaryCard(
                summary = todaySummary,
                scopeLabel = subcategory,
                uiState = uiState,
                onSelectFilter = { targetFilter ->
                    statusFilterName = targetFilter.name
                    activeViewName = LinkedInHubView.OVERVIEW.name
                },
                onOpenNext = { next -> selectedEntryKey = next.key }
            )
        }

        item(key = "sub-search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Buscar em $subcategory...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = p.textSec
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Limpar busca",
                                tint = p.textSec
                            )
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "sub-view-tabs") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LinkedInHubView.entries, key = { it.name }) { tab ->
                    FilterChipPill(
                        label = tab.label,
                        selected = activeView == tab,
                        onClick = { activeViewName = tab.name }
                    )
                }
            }
        }

        item(key = "sub-status-filter") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(LinkedInStatusFilter.entries, key = { it.name }) { filter ->
                    val count = searchedEntries.count { it.matchesStatusFilter(filter) }
                    FilterChipPill(
                        label = "${filter.label} ($count)",
                        selected = statusFilter == filter,
                        onClick = { statusFilterName = filter.name }
                    )
                }
            }
        }

        when (activeView) {
            LinkedInHubView.CALENDAR -> {
                item(key = "sub-calendar") {
                    LinkedInCalendarCard(
                        mode = calendarMode,
                        onModeChange = { calendarModeName = it.name },
                        selectedDate = selectedDate,
                        today = today,
                        indicatorsByDate = calendarIndicators,
                        onSelectDate = { selectedDateIso = it.toString() },
                        onPreviousPeriod = {
                            val next = when (calendarMode) {
                                LinkedInCalendarMode.WEEK -> selectedDate.minusWeeks(1)
                                LinkedInCalendarMode.MONTH -> selectedDate.minusMonths(1)
                            }
                            selectedDateIso = next.toString()
                        },
                        onNextPeriod = {
                            val next = when (calendarMode) {
                                LinkedInCalendarMode.WEEK -> selectedDate.plusWeeks(1)
                                LinkedInCalendarMode.MONTH -> selectedDate.plusMonths(1)
                            }
                            selectedDateIso = next.toString()
                        },
                        onJumpToday = { selectedDateIso = today.toString() }
                    )
                }

                val dayEntries = filteredEntries
                    .filter { it.calendarDate == selectedDate }
                    .sortedBy { it.plannedAtSec ?: it.sortEpochSec ?: Long.MAX_VALUE }

                if (dayEntries.isEmpty()) {
                    item(key = "sub-cal-empty") {
                        FioCard {
                            Text(
                                text = "Nenhuma ocorrência em $subcategory nesta data.",
                                color = p.textSec,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    items(dayEntries, key = { "sub-cal-${it.key}" }) { entry ->
                        LinkedInEditorialEntryCard(
                            entry = entry,
                            onOpenDetails = { selectedEntryKey = entry.key },
                            onOpenItem = onOpenItem
                        )
                    }
                }
            }

            LinkedInHubView.HISTORY -> {
                val historyEntries = if (statusFilter == LinkedInStatusFilter.ALL && query.isBlank()) {
                    filteredEntries.filter {
                        it.isPublishedConfirmed || it.isFailed || it.isUncertain || it.isRejectedOrCancelled ||
                            (it.calendarDate != null && it.calendarDate.isBefore(today))
                    }
                } else {
                    filteredEntries
                }.sortedByDescending { it.finishedAtSec ?: it.sortEpochSec ?: Long.MIN_VALUE }

                if (historyEntries.isEmpty()) {
                    item(key = "sub-hist-empty") {
                        FioCard {
                            Text(
                                text = "Nenhum registro histórico em $subcategory para este filtro.",
                                color = p.textSec,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    items(historyEntries, key = { "sub-hist-${it.key}" }) { entry ->
                        LinkedInEditorialEntryCard(
                            entry = entry,
                            onOpenDetails = { selectedEntryKey = entry.key },
                            onOpenItem = onOpenItem
                        )
                    }
                }
            }

            LinkedInHubView.OVERVIEW -> {
                if (filteredEntries.isEmpty()) {
                    item(key = "sub-ov-empty") {
                        FioCard {
                            Text(
                                text = "Nenhum item em $subcategory para este filtro.",
                                color = p.textSec,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                } else {
                    items(filteredEntries, key = { "sub-ov-${it.key}" }) { entry ->
                        LinkedInEditorialEntryCard(
                            entry = entry,
                            onOpenDetails = { selectedEntryKey = entry.key },
                            onOpenItem = onOpenItem
                        )
                    }
                }
            }
        }

        item(key = "sub-new-request") {
            FioButton(
                text = "+ Nova pauta em $subcategory",
                onClick = onNewRequest,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
