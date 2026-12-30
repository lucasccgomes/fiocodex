package br.com.fiocodex.app.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.fiocodex.app.data.AccessRequired
import br.com.fiocodex.app.data.ApiException
import br.com.fiocodex.app.data.AppStateResponse
import br.com.fiocodex.app.data.DemoFixtures
import br.com.fiocodex.app.data.EventsWebSocketClient
import br.com.fiocodex.app.data.FioCodexApiClient
import br.com.fiocodex.app.data.FioCodexRepository
import br.com.fiocodex.app.data.PairingQrPayload
import br.com.fiocodex.app.data.SecureSessionStore
import br.com.fiocodex.app.data.ThemePreference
import br.com.fiocodex.app.data.WorkItem
import br.com.fiocodex.app.security.NotificationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FioCodexUiState(
    val isPaired: Boolean = false,
    val isDemoMode: Boolean = false,
    val serverHost: String = "",
    val lastServerUrl: String = "",
    val deviceId: String = "",
    val expiresAt: String = "",
    val appState: AppStateResponse = AppStateResponse(),
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isOffline: Boolean = false,
    val wsConnected: Boolean = false,
    val uncertainItemIds: Set<String> = emptySet(),
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val biometricsRequired: Boolean = true,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
    val accessChallenge: AccessRequired? = null,
    val requireRePairing: Boolean = false
) {
    val allUncertainCount: Int
        get() = uncertainItemIds.size + appState.items.count { it.status.equals("uncertain", ignoreCase = true) }

    fun canDecideItem(item: WorkItem): Boolean {
        return accessChallenge == null && !isSubmitting && item.canDecide && !isOffline && !uncertainItemIds.contains(item.id)
    }
}

class FioCodexViewModel(application: Application) : AndroidViewModel(application) {
    private val apiClient = FioCodexApiClient()
    private val sessionStore = SecureSessionStore(application)
    private val repository = FioCodexRepository(apiClient, sessionStore)
    private val wsClient = EventsWebSocketClient(repository.getOkHttpClient())

    private val _uiState = MutableStateFlow(FioCodexUiState())
    val uiState: StateFlow<FioCodexUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null

    init {
        NotificationHelper.ensureChannels(application)
        restoreInitialState()
    }

    private fun restoreInitialState() {
        val theme = repository.loadThemePreference()
        val bio = repository.loadBiometricsRequired()
        val demo = repository.isDemoMode()
        val session = repository.loadStoredSession()
        val lastUrl = repository.lastServerUrl()

        if (demo) {
            val demoState = repository.enableDemoMode()
            _uiState.value = FioCodexUiState(
                isPaired = false,
                isDemoMode = true,
                serverHost = DemoFixtures.DEMO_HOST,
                lastServerUrl = lastUrl,
                appState = demoState,
                themePreference = theme,
                biometricsRequired = bio
            )
            return
        }

        if (session != null) {
            val cached = repository.loadCachedState() ?: AppStateResponse()
            _uiState.value = FioCodexUiState(
                isPaired = true,
                isDemoMode = false,
                serverHost = repository.extractHost(session.serverUrl).orEmpty(),
                lastServerUrl = session.serverUrl,
                deviceId = session.deviceId,
                expiresAt = session.expiresAt,
                appState = cached,
                themePreference = theme,
                biometricsRequired = bio
            )
            startRealtimeSync()
            refreshState()
        } else {
            _uiState.value = FioCodexUiState(
                isPaired = false,
                isDemoMode = false,
                lastServerUrl = lastUrl,
                themePreference = theme,
                biometricsRequired = bio
            )
        }
    }

    fun startRealtimeSync() {
        val current = _uiState.value
        if (current.isDemoMode || !current.isPaired) return
        val session = repository.loadStoredSession() ?: return

        wsClient.connect(
            baseUrl = session.serverUrl,
            token = session.token,
            onConnected = {
                _uiState.update { it.copy(wsConnected = true, isOffline = false) }
            },
            onUpdate = { br.com.fiocodex.app.update.AppUpdates.schedule(getApplication(), fromServer = true) },
            onEventReceived = {
                refreshState(silent = true)
            },
            onDisconnected = {
                _uiState.update { it.copy(wsConnected = false) }
            }
        )

        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive) {
                delay(20_000)
                if (!_uiState.value.isDemoMode && _uiState.value.isPaired) {
                    refreshState(silent = true)
                }
            }
        }
    }

    fun stopRealtimeSync() {
        wsClient.disconnect()
        pollingJob?.cancel()
        pollingJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopRealtimeSync()
    }

    fun clearMessages() {
        _uiState.update { it.copy(bannerMessage = null, errorMessage = null) }
    }

    fun reportError(message: String) {
        if (message.isNotBlank()) {
            _uiState.update { it.copy(errorMessage = message) }
        }
    }

    fun parseQr(rawText: String): PairingQrPayload? = repository.parseQr(rawText)

    fun extractHost(url: String): String? = repository.extractHost(url)

    fun setThemePreference(theme: ThemePreference) {
        repository.saveThemePreference(theme)
        _uiState.update { it.copy(themePreference = theme) }
    }

    fun setBiometricsRequired(required: Boolean) {
        repository.saveBiometricsRequired(required)
        _uiState.update { it.copy(biometricsRequired = required) }
    }

    fun enterDemoMode() {
        stopRealtimeSync()
        val state = repository.enableDemoMode()
        _uiState.update {
            it.copy(
                isDemoMode = true,
                serverHost = DemoFixtures.DEMO_HOST,
                appState = state,
                isOffline = false,
                uncertainItemIds = emptySet(),
                errorMessage = null,
                bannerMessage = "Modo demonstrativo ativado (dados 100% fictícios).",
                requireRePairing = false
            )
        }
    }

    fun exitDemoMode() {
        repository.exitDemoMode()
        val session = repository.loadStoredSession()
        if (session != null) {
            _uiState.update {
                it.copy(
                    isDemoMode = false,
                    isPaired = true,
                    serverHost = repository.extractHost(session.serverUrl).orEmpty(),
                    deviceId = session.deviceId,
                    expiresAt = session.expiresAt,
                    appState = repository.loadCachedState() ?: AppStateResponse(),
                    bannerMessage = "Retornado ao servidor pareado."
                )
            }
            startRealtimeSync()
            refreshState()
        } else {
            _uiState.update {
                it.copy(
                    isDemoMode = false,
                    isPaired = false,
                    serverHost = "",
                    appState = AppStateResponse(),
                    bannerMessage = null
                )
            }
        }
    }

    private var deferredPair: Triple<String, String, String>? = null

    fun finishAccess(success: Boolean, onPaired: () -> Unit) {
        val pending = deferredPair
        deferredPair = null
        _uiState.update { it.copy(accessChallenge = null, isOffline = true) }
        if (!success) {
            reportError("Login cancelado. Atualize para tentar novamente.")
            return
        }
        if (pending != null) {
            pairWithServer(pending.first, pending.second, pending.third, onPaired)
        } else if (_uiState.value.isPaired) {
            startRealtimeSync()
            refreshState()
        }
    }

    fun pairWithServer(
        rawUrl: String,
        code: String,
        deviceName: String,
        onPaired: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, bannerMessage = null) }
            var paired = false
            try {
                val session = repository.pairDevice(rawUrl, code, deviceName)
                paired = true
                val state = repository.fetchState(demo = false)
                _uiState.update {
                    it.copy(
                        isPaired = true,
                        isDemoMode = false,
                        isSubmitting = false,
                        isOffline = false,
                        serverHost = repository.extractHost(session.serverUrl).orEmpty(),
                        lastServerUrl = session.serverUrl,
                        deviceId = session.deviceId,
                        expiresAt = session.expiresAt,
                        appState = state,
                        uncertainItemIds = emptySet(),
                        requireRePairing = false,
                        bannerMessage = "Dispositivo pareado com segurança no Android Keystore."
                    )
                }
                startRealtimeSync()
                onPaired()
            } catch (ex: AccessRequired) {
                if (!paired) deferredPair = Triple(rawUrl, code, deviceName)
                handleException(ex)
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun refreshState(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            try {
                val demo = _uiState.value.isDemoMode
                val state = repository.fetchState(demo = demo)
                _uiState.update {
                    it.copy(
                        appState = state,
                        isLoading = false,
                        isOffline = false,
                        uncertainItemIds = emptySet()
                    )
                }
            } catch (ex: Exception) {
                if (!silent || ex is ApiException.Unauthorized || ex is AccessRequired) {
                    handleException(ex)
                } else if (ex is ApiException.NetworkFailure) {
                    _uiState.update { it.copy(isOffline = true, isLoading = false) }
                }
            }
        }
    }

    fun submitDecision(
        item: WorkItem,
        decision: String,
        comment: String,
        publicConsent: Boolean,
        onCompleted: (updatedItem: WorkItem?) -> Unit
    ) {
        if (!_uiState.value.canDecideItem(item)) {
            _uiState.update {
                it.copy(errorMessage = "Decisão bloqueada: verifique conexão e status pendente no servidor.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null, bannerMessage = null) }
            try {
                val updated = repository.submitDecision(
                    demo = _uiState.value.isDemoMode,
                    item = item,
                    decision = decision,
                    comment = comment,
                    publicConsent = publicConsent
                )
                if (decision == "approve") {
                    if (!_uiState.value.isDemoMode) br.com.fiocodex.app.LauncherIcon.approved(getApplication())
                    br.com.fiocodex.app.ui.components.PersonalIcon.approvedAt.value =
                        android.os.SystemClock.elapsedRealtime()
                }
                val label = when (decision) {
                    "approve" -> "Versão ${item.versionLabel} aprovada."
                    "reject" -> "Versão ${item.versionLabel} recusada."
                    "revise" -> "Alteração solicitada para ${item.versionLabel}."
                    else -> "Decisão registrada."
                }
                _uiState.update {
                    it.copy(
                        appState = updated,
                        isSubmitting = false,
                        isOffline = false,
                        uncertainItemIds = it.uncertainItemIds - item.id,
                        bannerMessage = label
                    )
                }
                onCompleted(updated.items.firstOrNull { it.id == item.id })
            } catch (ex: ApiException.UncertainOutcome) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        isOffline = true,
                        uncertainItemIds = it.uncertainItemIds + item.id,
                        errorMessage = ex.message
                    )
                }
            } catch (ex: ApiException.Conflict) {
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = ex.message)
                }
                refreshState()
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun createRequest(
        category: String,
        subcategory: String,
        title: String,
        body: String,
        model: String,
        onCreated: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.createItem(
                    demo = _uiState.value.isDemoMode,
                    category = category,
                    subcategory = subcategory,
                    title = title,
                    body = body,
                    model = model
                )
                _uiState.update {
                    it.copy(
                        appState = state,
                        isSubmitting = false,
                        bannerMessage = "Solicitação enviada para a fila."
                    )
                }
                onCreated()
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun organize(id: String, operation: String) {
        val current = _uiState.value
        if (current.isDemoMode || current.isSubmitting || current.isOffline) return
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val state = repository.organize(id, operation)
                _uiState.update { it.copy(appState = state, isSubmitting = false) }
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun sendMessage(itemId: String, body: String, onSent: () -> Unit = {}) {
        if (body.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.sendMessage(_uiState.value.isDemoMode, itemId, body)
                _uiState.update {
                    it.copy(appState = state, isSubmitting = false)
                }
                onSent()
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun createCategory(name: String, parent: String, onCreated: () -> Unit = {}) {
        if (name.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.createCategory(_uiState.value.isDemoMode, name, parent)
                _uiState.update {
                    it.copy(
                        appState = state,
                        isSubmitting = false,
                        bannerMessage = "Categoria \"$name\" criada."
                    )
                }
                onCreated()
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun updateCategory(
        categoryId: String,
        name: String? = null,
        muted: Boolean? = null,
        archived: Boolean? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.updateCategory(
                    demo = _uiState.value.isDemoMode,
                    categoryId = categoryId,
                    name = name,
                    muted = muted,
                    archived = archived
                )
                _uiState.update {
                    it.copy(appState = state, isSubmitting = false, bannerMessage = "Categoria atualizada.")
                }
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun toggleServerPaused(paused: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.setPaused(_uiState.value.isDemoMode, paused)
                _uiState.update {
                    it.copy(
                        appState = state,
                        isSubmitting = false,
                        bannerMessage = if (paused) "Automações pausadas no servidor." else "Automações retomadas."
                    )
                }
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            try {
                val state = repository.revokeDevice(_uiState.value.isDemoMode, deviceId)
                _uiState.update {
                    it.copy(
                        appState = state,
                        isSubmitting = false,
                        bannerMessage = "Acesso do dispositivo revogado."
                    )
                }
            } catch (ex: Exception) {
                handleException(ex)
            }
        }
    }

    fun simulateDemoOffline(offline: Boolean) {
        if (!_uiState.value.isDemoMode) return
        _uiState.update {
            it.copy(
                isOffline = offline,
                bannerMessage = if (offline) "Simulação offline ativada (decisões bloqueadas)." else "Conexão simulada restaurada."
            )
        }
    }

    private fun handleException(ex: Exception) {
        when (ex) {
            is AccessRequired -> {
                stopRealtimeSync()
                _uiState.update { it.copy(isOffline = true, isLoading = false, isSubmitting = false,
                    accessChallenge = it.accessChallenge ?: ex) }
            }
            is ApiException.Unauthorized -> {
                stopRealtimeSync()
                repository.clearSession()
                _uiState.update {
                    it.copy(
                        appState = AppStateResponse(),
                        isPaired = false,
                        isLoading = false,
                        isSubmitting = false,
                        requireRePairing = true,
                        errorMessage = ex.message
                    )
                }
            }
            is ApiException.NetworkFailure -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSubmitting = false,
                        isOffline = true,
                        errorMessage = ex.message
                    )
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSubmitting = false,
                        errorMessage = ex.message ?: "Não foi possível concluir a operação."
                    )
                }
            }
        }
    }
}
