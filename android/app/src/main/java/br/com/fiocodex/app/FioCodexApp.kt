package br.com.fiocodex.app

import android.animation.ValueAnimator
import br.com.fiocodex.app.alerts.ApprovalService
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.security.BiometricGate
import br.com.fiocodex.app.ui.components.BottomTab
import br.com.fiocodex.app.ui.components.FioBottomBar
import br.com.fiocodex.app.ui.components.FioTopBar
import br.com.fiocodex.app.ui.components.ModeAndStatusBanner
import br.com.fiocodex.app.ui.navigation.FioCodexRoute
import br.com.fiocodex.app.ui.screens.AiConsumptionScreen
import br.com.fiocodex.app.ui.screens.AlertsSettingsScreen
import br.com.fiocodex.app.ui.screens.CategoriesScreen
import br.com.fiocodex.app.ui.screens.DecisionReceiptScreen
import br.com.fiocodex.app.ui.screens.DevicesScreen
import br.com.fiocodex.app.ui.screens.EditorialReviewScreen
import br.com.fiocodex.app.ui.screens.GitGatesScreen
import br.com.fiocodex.app.ui.screens.HistoryScreen
import br.com.fiocodex.app.ui.screens.HomeScreen
import br.com.fiocodex.app.ui.screens.LinkedInHubScreen
import br.com.fiocodex.app.ui.screens.LinkedInSubcategoryScreen
import br.com.fiocodex.app.ui.screens.NewRequestScreen
import br.com.fiocodex.app.ui.screens.PairingScreen
import br.com.fiocodex.app.ui.screens.PauseAutomationsScreen
import br.com.fiocodex.app.ui.screens.ProjectDetailScreen
import br.com.fiocodex.app.ui.screens.ProjectsHubScreen
import br.com.fiocodex.app.ui.screens.ResilienceScreen
import br.com.fiocodex.app.ui.screens.ServerScreen
import br.com.fiocodex.app.ui.screens.TaskThreadScreen
import br.com.fiocodex.app.ui.state.FioCodexViewModel
import br.com.fiocodex.app.ui.theme.FioCodexTheme
import br.com.fiocodex.app.ui.theme.FioTheme

@Composable
fun FioCodexApp(
    activity: FragmentActivity,
    viewModel: FioCodexViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.appState, uiState.isPaired, uiState.isDemoMode, uiState.isOffline) {
        if (uiState.isPaired && !uiState.isDemoMode && !uiState.isOffline) {
            LauncherIcon.sync(activity.applicationContext, uiState.appState)
        }
    }
    val notificationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) ApprovalService.startIfEligible(activity) }
    LaunchedEffect(uiState.isPaired, uiState.isDemoMode) {
        if (uiState.isPaired && !uiState.isDemoMode) ApprovalService.startIfEligible(activity)
        else if (!uiState.isLoading) ApprovalService.stop(activity)
        if (android.os.Build.VERSION.SDK_INT >= 33 && uiState.isPaired && !uiState.isDemoMode) {
            val prefs = activity.getPreferences(android.content.Context.MODE_PRIVATE)
            val permission = android.Manifest.permission.POST_NOTIFICATIONS
            if (!prefs.getBoolean("notifications_requested", false) &&
                activity.checkSelfPermission(permission) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                prefs.edit().putBoolean("notifications_requested", true).apply()
                notificationPermission.launch(permission)
            }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    val initialRoute: FioCodexRoute = if (uiState.isPaired || uiState.isDemoMode) {
        FioCodexRoute.Home
    } else {
        FioCodexRoute.Pairing
    }
    val backStackSaver = remember {
        listSaver<SnapshotStateList<FioCodexRoute>, String>(
            save = { stack -> stack.map { it.serialize() } },
            restore = { saved ->
                val restored = if (initialRoute == FioCodexRoute.Pairing) emptyList()
                else saved.mapNotNull { FioCodexRoute.deserialize(it) }
                mutableStateListOf<FioCodexRoute>().apply {
                    addAll(restored.ifEmpty { listOf(initialRoute) })
                }
            }
        )
    }
    val backStack = rememberSaveable(saver = backStackSaver) {
        mutableStateListOf<FioCodexRoute>(initialRoute)
    }
    val currentRoute = backStack.lastOrNull() ?: FioCodexRoute.Home

    fun navigate(route: FioCodexRoute) {
        if (backStack.lastOrNull() != route) {
            backStack.add(route)
        }
    }

    fun replaceTop(route: FioCodexRoute) {
        if (backStack.isEmpty()) {
            backStack.add(route)
        } else {
            backStack[backStack.lastIndex] = route
        }
    }

    fun replaceRoot(route: FioCodexRoute) {
        backStack.clear()
        backStack.add(route)
    }

    fun popBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    fun openItemSmart(item: WorkItem) {
        when {
            item.isNotice -> navigate(FioCodexRoute.Notices(item.id))
            item.status.equals("uncertain", ignoreCase = true) -> navigate(FioCodexRoute.Resilience)
            item.status.lowercase() in setOf("approved", "rejected", "done") ->
                navigate(FioCodexRoute.DecisionReceipt(item.id))
            item.isGitAction -> navigate(
                FioCodexRoute.GitGates(
                    projectName = item.subcategory.ifBlank { null },
                    remoteStage = item.action.lowercase() in setOf("push", "pr", "deploy")
                )
            )
            else -> navigate(FioCodexRoute.EditorialReview(item.id))
        }
    }

    fun runWithOptionalBiometrics(
        requiresBiometrics: Boolean,
        title: String,
        subtitle: String,
        action: () -> Unit
    ) {
        if (!requiresBiometrics || !uiState.biometricsRequired || uiState.isDemoMode) {
            action()
            return
        }
        BiometricGate.authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            onSuccess = action,
            onError = { err ->
                viewModel.reportError(err)
            }
        )
    }

    LaunchedEffect(uiState.requireRePairing) {
        if (uiState.requireRePairing) {
            replaceRoot(FioCodexRoute.Pairing)
        }
    }

    LaunchedEffect(uiState.bannerMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    BackHandler(enabled = backStack.size > 1) {
        popBack()
    }

    FioCodexTheme(themePreference = uiState.themePreference) {
        val p = FioTheme.palette
        uiState.accessChallenge?.let { challenge ->
            br.com.fiocodex.app.security.AccessLogin(
                origin = challenge.origin,
                teamHost = challenge.teamHost,
                onSuccess = { viewModel.finishAccess(true) { replaceRoot(FioCodexRoute.Home) } },
                onCancel = { viewModel.finishAccess(false) {} }
            )
        }
        val bottomTab = if (uiState.isPaired || uiState.isDemoMode) currentRoute.bottomTabOrNull() else null

        val (topTitle, topCrumb, pillTuple) = when (currentRoute) {
            FioCodexRoute.Home -> Triple(
                "FioCodex",
                null,
                if (uiState.isOffline) Triple("Offline", p.err, p.errBg)
                else if (uiState.appState.server.paused) Triple("Pausado", p.warn, p.warnBg)
                else Triple("Codex ativo", p.ok, p.okBg)
            )
            is FioCodexRoute.Notices -> Triple("Falhas e avisos", "Automações", Triple("Brasília", p.primary, p.primarySoft))
            FioCodexRoute.Tasks -> Triple("Tarefas", "Agenda", Triple("Brasília", p.primary, p.primarySoft))
            is FioCodexRoute.Decisions -> Triple(if (currentRoute.publication) "Publicações" else "Autorizações", "Decisões", Triple("Revisão", p.primary, p.primarySoft))
            FioCodexRoute.History -> Triple("Busca & Histórico", "Central", Triple("Auditoria", p.primary, p.primarySoft))
            FioCodexRoute.Categories -> Triple("Categorias", "Organização", Triple("${uiState.appState.categories.count { !it.archived }} ativas", p.primary, p.primarySoft))
            is FioCodexRoute.NewRequest -> Triple("Nova demanda", "Criar", Triple("Fila", p.primary, p.primarySoft))
            FioCodexRoute.AlertsSettings -> Triple("Alertas & Tema", "Preferências", Triple(uiState.themePreference.label, p.ok, p.okBg))
            FioCodexRoute.LinkedInHub -> {
                val pending = uiState.appState.items.count { it.category.equals("LinkedIn", true) && it.canDecide }
                Triple("LinkedIn", null, Triple("$pending pendente(s)", p.warn, p.warnBg))
            }
            is FioCodexRoute.LinkedInSubcategory -> Triple(currentRoute.subcategory, "LinkedIn", Triple("Isolado", p.primary, p.primarySoft))
            is FioCodexRoute.EditorialReview -> {
                val item = uiState.appState.items.firstOrNull { it.id == currentRoute.itemId }
                Triple("Prévia ${item?.versionLabel ?: ""}".trim(), "${item?.category ?: "Revisão"} › ${item?.subcategory ?: ""}".trimEnd(' ', '›'), Triple(item?.versionLabel ?: "v1", p.warn, p.warnBg))
            }
            is FioCodexRoute.DecisionReceipt -> {
                val item = uiState.appState.items.firstOrNull { it.id == currentRoute.itemId }
                val rej = item?.status.equals("rejected", true)
                val done = item?.status.equals("done", true)
                val statusPill = when {
                    rej -> Triple("Recusado", p.err, p.errBg)
                    done -> Triple("Concluído", p.ok, p.okBg)
                    else -> Triple("Aprovado", p.ok, p.okBg)
                }
                Triple("Recibo ${item?.versionLabel ?: ""}".trim(), "Auditoria", statusPill)
            }
            FioCodexRoute.ProjectsHub -> Triple("Projetos", null, Triple("Autorizações", p.proj, p.projSoft))
            is FioCodexRoute.ProjectDetail -> Triple(currentRoute.projectName, "Projetos", Triple("Isolado", p.proj, p.projSoft))
            is FioCodexRoute.TaskThread -> Triple("Conversa da tarefa", "Projetos", Triple("Thread", p.primary, p.primarySoft))
            is FioCodexRoute.GitGates -> Triple("Autorizações", currentRoute.projectName ?: "Projetos", Triple("Biometria", p.warn, p.warnBg))
            FioCodexRoute.AiConsumption -> Triple("IAs & Consumo", null, Triple("Multi-IA", p.warn, p.warnBg))
            FioCodexRoute.Server -> Triple("Servidor", null, Triple(if (uiState.isOffline) "Offline" else "Online", if (uiState.isOffline) p.err else p.ok, if (uiState.isOffline) p.errBg else p.okBg))
            FioCodexRoute.PauseAutomations -> Triple("Pausa de automações", "Servidor", Triple(if (uiState.appState.server.paused) "Pausado" else "Ativo", p.warn, p.warnBg))
            FioCodexRoute.Resilience -> Triple("Offline & Incerto", "Resiliência", Triple(if (uiState.isOffline) "Sem rede" else "OK", if (uiState.isOffline) p.err else p.ok, if (uiState.isOffline) p.errBg else p.okBg))
            FioCodexRoute.Pairing -> Triple("Pareamento & Biometria", "Segurança", Triple("HTTPS + Keystore", p.ok, p.okBg))
            FioCodexRoute.Devices -> Triple("Dispositivos pareados", "Segurança", Triple("${uiState.appState.devices.size} ativo(s)", p.primary, p.primarySoft))
        }

        Scaffold(
            containerColor = p.canvas,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column(modifier = Modifier.background(p.canvas)) {
                    FioTopBar(
                        title = topTitle,
                        crumb = topCrumb,
                        onBack = if (backStack.size > 1) ({ popBack() }) else null,
                        pillLabel = pillTuple.first,
                        pillColor = pillTuple.second,
                        pillBg = pillTuple.third,
                        onPillClick = if (currentRoute == FioCodexRoute.Home) ({ navigate(FioCodexRoute.Server) }) else null
                    )
                    if (uiState.isPaired || uiState.isDemoMode) {
                        ModeAndStatusBanner(
                            isDemo = uiState.isDemoMode,
                            isOffline = uiState.isOffline,
                            isPaused = uiState.appState.server.paused,
                            uncertainCount = uiState.allUncertainCount,
                            onOpenResilience = { navigate(FioCodexRoute.Resilience) },
                            onExitDemo = {
                                viewModel.exitDemoMode()
                                if (!viewModel.uiState.value.isPaired) replaceRoot(FioCodexRoute.Pairing)
                            }
                        )
                    }
                }
            },
            bottomBar = {
                if (bottomTab != null) {
                    FioBottomBar(
                        currentTab = bottomTab,
                        onSelect = { tab ->
                            val target = when (tab) {
                                BottomTab.HOME -> FioCodexRoute.Home
                                BottomTab.LINKEDIN -> FioCodexRoute.LinkedInHub
                                BottomTab.PROJECTS -> FioCodexRoute.ProjectsHub
                                BottomTab.AIS -> FioCodexRoute.AiConsumption
                                BottomTab.SERVER -> FioCodexRoute.Server
                            }
                            replaceRoot(target)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        if (ValueAnimator.areAnimatorsEnabled()) {
                            (fadeIn(tween(185)) + slideInVertically(tween(245)) { it / 36 }) togetherWith
                                (fadeOut(tween(120)) + scaleOut(tween(150), targetScale = .986f))
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "route_transition"
                ) { activeRoute ->
                when (activeRoute) {
                    FioCodexRoute.Home -> HomeScreen(
                        uiState = uiState,
                        onNotices = { navigate(FioCodexRoute.Notices()) },
                        onOpenTasks = { navigate(FioCodexRoute.Tasks) },
                        onOpenSearch = { navigate(FioCodexRoute.History) },
                        onOpenLinkedIn = { navigate(FioCodexRoute.Decisions(true)) },
                        onAuthorizations = { navigate(FioCodexRoute.Decisions(false)) },
                        onOpenItem = ::openItemSmart,
                        onOpenNewRequest = { navigate(FioCodexRoute.NewRequest()) },
                        onOpenCategories = { navigate(FioCodexRoute.Categories) },
                        onOpenAlerts = { navigate(FioCodexRoute.AlertsSettings) },
                        onOpenPairing = { navigate(FioCodexRoute.Pairing) },
                        onRefresh = { viewModel.refreshState() }
                    )

                    is FioCodexRoute.Notices -> br.com.fiocodex.app.ui.screens.NoticesScreen(
                        activeRoute.id, uiState,
                        { navigate(FioCodexRoute.Notices(it)) },
                        { navigate(FioCodexRoute.TaskThread(it)) },
                        viewModel::organize,
                        { id, message -> viewModel.sendMessage(id, message) }
                    )
                    FioCodexRoute.Tasks -> br.com.fiocodex.app.ui.screens.TasksScreen(
                        uiState, ::openItemSmart, { viewModel.refreshState() }
                    )
                    is FioCodexRoute.Decisions -> HistoryScreen(
                        uiState, if (activeRoute.publication) "Publicações" else "Autorizações", ::openItemSmart
                    )
                    FioCodexRoute.History -> HistoryScreen(
                        uiState = uiState,
                        onOpenItem = ::openItemSmart
                    )

                    FioCodexRoute.Categories -> CategoriesScreen(
                        uiState = uiState,
                        onCreateCategory = { name, parent -> viewModel.createCategory(name, parent) },
                        onUpdateCategory = { id, name, muted, archived ->
                            viewModel.updateCategory(id, name, muted, archived)
                        },
                        onOpenLinkedIn = { replaceRoot(FioCodexRoute.LinkedInHub) },
                        onOpenProjects = { replaceRoot(FioCodexRoute.ProjectsHub) },
                        onOpenAlerts = { navigate(FioCodexRoute.AlertsSettings) }
                    )

                    is FioCodexRoute.NewRequest -> NewRequestScreen(
                        uiState = uiState,
                        initialCategory = activeRoute.initialCategory,
                        initialSubcategory = activeRoute.initialSubcategory,
                        initialModel = activeRoute.initialModel,
                        onSubmit = { cat, sub, title, body, model ->
                            viewModel.createRequest(cat, sub, title, body, model) {
                                popBack()
                            }
                        },
                        onOpenAiConsumption = { navigate(FioCodexRoute.AiConsumption) }
                    )

                    FioCodexRoute.AlertsSettings -> AlertsSettingsScreen(
                        uiState = uiState,
                        onSelectTheme = viewModel::setThemePreference,
                        onToggleBiometrics = { enabled ->
                            if (enabled) {
                                viewModel.setBiometricsRequired(true)
                            } else if (uiState.isDemoMode) {
                                viewModel.setBiometricsRequired(false)
                            } else {
                                runWithOptionalBiometrics(true, "Segurança", "Confirmar mudança de proteção") {
                                    viewModel.setBiometricsRequired(false)
                                }
                            }
                        },
                        onToggleCategoryMuted = { id, muted -> viewModel.updateCategory(id, muted = muted) },
                        onOpenPauseAutomations = { navigate(FioCodexRoute.PauseAutomations) }
                    )

                    FioCodexRoute.LinkedInHub -> LinkedInHubScreen(
                        uiState = uiState,
                        onOpenSubcategory = { sub -> navigate(FioCodexRoute.LinkedInSubcategory(sub)) },
                        onOpenItem = ::openItemSmart,
                        onNewRequest = { sub -> navigate(FioCodexRoute.NewRequest("LinkedIn", sub)) }
                    )

                    is FioCodexRoute.LinkedInSubcategory -> LinkedInSubcategoryScreen(
                        subcategory = activeRoute.subcategory,
                        uiState = uiState,
                        onOpenItem = ::openItemSmart,
                        onNewRequest = {
                            navigate(FioCodexRoute.NewRequest("LinkedIn", activeRoute.subcategory))
                        }
                    )

                    is FioCodexRoute.EditorialReview -> {
                        val item = uiState.appState.items.firstOrNull { it.id == activeRoute.itemId }
                        EditorialReviewScreen(
                            item = item,
                            uiState = uiState,
                            onApproveWithBiometrics = { target, publicConsent ->
                                runWithOptionalBiometrics(
                                    requiresBiometrics = target.isSensitiveAction,
                                    title = "Confirmar aprovação ${target.versionLabel}",
                                    subtitle = "Autorizar ${target.action} para ${target.shortDigest}"
                                ) {
                                    viewModel.submitDecision(target, "approve", "", publicConsent) {
                                        replaceTop(FioCodexRoute.DecisionReceipt(target.id))
                                    }
                                }
                            },
                            onRevise = { target, comment ->
                                viewModel.submitDecision(target, "revise", comment, false) {}
                            },
                            onReject = { target, reason ->
                                viewModel.submitDecision(target, "reject", reason, false) {
                                    replaceTop(FioCodexRoute.DecisionReceipt(target.id))
                                }
                            },
                            onOpenThread = { id -> navigate(FioCodexRoute.TaskThread(id)) },
                            onRefresh = { viewModel.refreshState() },
                            onBack = ::popBack
                        )
                    }

                    is FioCodexRoute.DecisionReceipt -> {
                        val item = uiState.appState.items.firstOrNull { it.id == activeRoute.itemId }
                        DecisionReceiptScreen(
                            item = item,
                            uiState = uiState,
                            onBackToQueue = {
                                if (item?.category.equals("LinkedIn", true)) {
                                    replaceRoot(FioCodexRoute.LinkedInHub)
                                } else {
                                    replaceRoot(FioCodexRoute.Home)
                                }
                            },
                            onOpenHistory = { navigate(FioCodexRoute.History) },
                            onNewRequest = { navigate(FioCodexRoute.NewRequest()) }
                        )
                    }

                    FioCodexRoute.ProjectsHub -> ProjectsHubScreen(
                        uiState = uiState,
                        onOpenProject = { proj -> navigate(FioCodexRoute.ProjectDetail(proj)) },
                        onOpenGitGates = { navigate(FioCodexRoute.GitGates(null, false)) },
                        onOpenNewRequest = { navigate(FioCodexRoute.NewRequest("Projetos", "")) }
                    )

                    is FioCodexRoute.ProjectDetail -> ProjectDetailScreen(
                        projectName = activeRoute.projectName,
                        uiState = uiState,
                        onOpenTaskThread = { id -> navigate(FioCodexRoute.TaskThread(id)) },
                        onOpenGitLocal = { navigate(FioCodexRoute.GitGates(activeRoute.projectName, false)) },
                        onOpenGitRemote = { navigate(FioCodexRoute.GitGates(activeRoute.projectName, true)) },
                        onOpenResilience = { navigate(FioCodexRoute.Resilience) }
                    )

                    is FioCodexRoute.TaskThread -> {
                        val item = uiState.appState.items.firstOrNull { it.id == activeRoute.itemId }
                        TaskThreadScreen(
                            item = item,
                            uiState = uiState,
                            onSendMessage = { id, body -> viewModel.sendMessage(id, body) },
                            onOpenGitGates = { proj, remote ->
                                navigate(FioCodexRoute.GitGates(proj.ifBlank { null }, remote))
                            },
                            onBack = ::popBack
                        )
                    }

                    is FioCodexRoute.GitGates -> GitGatesScreen(
                        projectName = activeRoute.projectName,
                        initialRemoteStage = activeRoute.remoteStage,
                        uiState = uiState,
                        onApproveWithBiometrics = { target, publicConsent ->
                            runWithOptionalBiometrics(
                                requiresBiometrics = target.isSensitiveAction,
                                title = "Confirmar gate ${target.action.uppercase()}",
                                subtitle = "${target.title} (${target.shortDigest})"
                            ) {
                                viewModel.submitDecision(target, "approve", "", publicConsent) {}
                            }
                        },
                        onRevise = { target, comment ->
                            viewModel.submitDecision(target, "revise", comment, false) {}
                        },
                        onReject = { target, reason ->
                            viewModel.submitDecision(target, "reject", reason, false) {}
                        },
                        onOpenThread = { id -> navigate(FioCodexRoute.TaskThread(id)) }
                    )

                    FioCodexRoute.AiConsumption -> AiConsumptionScreen(
                        uiState = uiState,
                        onSelectModelForRequest = { navigate(FioCodexRoute.NewRequest(initialModel = it)) }
                    )

                    FioCodexRoute.Server -> ServerScreen(
                        uiState = uiState,
                        onRefresh = { viewModel.refreshState() },
                        onOpenPause = { navigate(FioCodexRoute.PauseAutomations) },
                        onOpenResilience = { navigate(FioCodexRoute.Resilience) },
                        onOpenPairing = { navigate(FioCodexRoute.Pairing) },
                        onOpenDevices = { navigate(FioCodexRoute.Devices) },
                        onOpenAlertsSettings = { navigate(FioCodexRoute.AlertsSettings) }
                    )

                    FioCodexRoute.PauseAutomations -> PauseAutomationsScreen(
                        uiState = uiState,
                        onSetPaused = { paused -> viewModel.toggleServerPaused(paused) },
                        onOpenResilience = { navigate(FioCodexRoute.Resilience) }
                    )

                    FioCodexRoute.Resilience -> ResilienceScreen(
                        uiState = uiState,
                        onConsultServerState = { viewModel.refreshState() },
                        onToggleDemoOffline = { offline -> viewModel.simulateDemoOffline(offline) }
                    )

                    FioCodexRoute.Pairing -> PairingScreen(
                        uiState = uiState,
                        parseQr = viewModel::parseQr,
                        extractHost = viewModel::extractHost,
                        onPair = { url, code, name ->
                            runWithOptionalBiometrics(
                                requiresBiometrics = true,
                                title = "Concluir pareamento FioCodex",
                                subtitle = "Proteger token no Android Keystore"
                            ) {
                                viewModel.pairWithServer(url, code, name) {
                                    replaceRoot(FioCodexRoute.Home)
                                }
                            }
                        },
                        onEnterDemoMode = {
                            viewModel.enterDemoMode()
                            replaceRoot(FioCodexRoute.Home)
                        },
                        onOpenDevices = { navigate(FioCodexRoute.Devices) }
                    )

                    FioCodexRoute.Devices -> DevicesScreen(
                        uiState = uiState,
                        onRevokeDeviceWithBiometrics = { devId, devName ->
                            runWithOptionalBiometrics(
                                requiresBiometrics = true,
                                title = "Revogar dispositivo",
                                subtitle = "Invalidar acesso de $devName"
                            ) {
                                viewModel.revokeDevice(devId)
                            }
                        },
                        onOpenPairing = { navigate(FioCodexRoute.Pairing) }
                    )
                }
                }
            }
        }
    }
}
