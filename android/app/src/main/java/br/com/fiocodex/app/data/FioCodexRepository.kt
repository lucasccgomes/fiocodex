package br.com.fiocodex.app.data

import java.util.UUID

class FioCodexRepository(
    private val apiClient: FioCodexApiClient,
    private val sessionStore: SecureSessionStore? = null
) {
    private var demoState: AppStateResponse = DemoFixtures.initialState()

    fun isDemoMode(): Boolean = sessionStore?.loadDemoMode() ?: false

    fun enableDemoMode(): AppStateResponse {
        sessionStore?.saveDemoMode(true)
        demoState = DemoFixtures.initialState()
        return demoState
    }

    fun exitDemoMode() {
        sessionStore?.saveDemoMode(false)
    }

    fun loadStoredSession(): StoredSession? = sessionStore?.loadSession()

    fun loadCachedState(): AppStateResponse? = sessionStore?.loadCachedState()

    fun lastServerUrl(): String = sessionStore?.lastServerUrl().orEmpty()

    fun loadThemePreference(): ThemePreference =
        sessionStore?.loadThemePreference() ?: ThemePreference.SYSTEM

    fun saveThemePreference(theme: ThemePreference) {
        sessionStore?.saveThemePreference(theme)
    }

    fun loadBiometricsRequired(): Boolean =
        sessionStore?.loadBiometricsRequired() ?: true

    fun saveBiometricsRequired(required: Boolean) {
        sessionStore?.saveBiometricsRequired(required)
    }

    fun clearSession() {
        sessionStore?.clearSession()
    }

    fun parseQr(rawText: String): PairingQrPayload? = apiClient.parseQrPayload(rawText)

    fun extractHost(url: String): String? = apiClient.extractHost(url)

    fun normalizeUrl(url: String): String = apiClient.normalizeBaseUrl(url)

    suspend fun verifyHealth(baseUrl: String): Boolean {
        return apiClient.health(baseUrl).ok
    }

    suspend fun pairDevice(
        baseUrl: String,
        code: String,
        deviceName: String
    ): StoredSession {
        val normalized = apiClient.normalizeBaseUrl(baseUrl)
        val health = apiClient.health(normalized)
        if (!health.ok) {
            throw ApiException.ServerFailure(503, "Servidor respondeu saúde indisponível.")
        }
        val response = apiClient.pair(normalized, code, deviceName)
        val session = StoredSession(
            serverUrl = normalized,
            token = response.token,
            deviceId = response.deviceId,
            expiresAt = response.expiresAt
        )
        sessionStore?.saveSession(session)
        return session
    }

    suspend fun fetchState(demo: Boolean): AppStateResponse {
        if (demo) {
            return demoState
        }
        val session = requireSession()
        val state = apiClient.fetchState(session.serverUrl, session.token)
        sessionStore?.saveCachedState(state)
        return state
    }

    suspend fun createItem(
        demo: Boolean,
        category: String,
        subcategory: String,
        title: String,
        body: String,
        model: String
    ): AppStateResponse {
        if (demo) {
            val newId = "item-demo-${UUID.randomUUID().toString().take(8)}"
            val action = if (category.equals("LinkedIn", ignoreCase = true)) "publish" else "plan"
            val item = WorkItem(
                id = newId,
                category = category.trim(),
                subcategory = subcategory.trim(),
                title = title.trim(),
                body = body.trim(),
                model = model.trim(),
                action = action,
                target = if (action == "publish") "Perfil Pessoal · LinkedIn (Público)" else "Workspace local",
                status = "pending",
                version = 1,
                digest = DemoFixtures.randomShortHash(),
                updatedAt = DemoFixtures.nowIso()
            )
            val ev = AuditEvent(
                id = "ev-${UUID.randomUUID().toString().take(8)}",
                itemId = newId,
                kind = "created",
                version = 1,
                createdAt = DemoFixtures.nowIso()
            )
            demoState = demoState.copy(
                items = listOf(item) + demoState.items,
                events = listOf(ev) + demoState.events
            )
            return demoState
        }
        val session = requireSession()
        apiClient.createItem(
            session.serverUrl,
            session.token,
            CreateItemRequest(
                category = category.trim(),
                subcategory = subcategory.trim(),
                title = title.trim(),
                body = body.trim(),
                model = model.trim()
            )
        )
        return fetchState(demo = false)
    }

    suspend fun organize(id: String, operation: String): AppStateResponse {
        val session = requireSession()
        apiClient.organize(session.serverUrl, session.token, id, operation)
        return fetchState(demo = false)
    }

    suspend fun sendMessage(
        demo: Boolean,
        itemId: String,
        body: String
    ): AppStateResponse {
        if (demo) {
            val userMsg = ItemMessage(
                id = "msg-${UUID.randomUUID().toString().take(8)}",
                itemId = itemId,
                body = body.trim(),
                author = "Você",
                createdAt = DemoFixtures.nowIso()
            )
            demoState = demoState.copy(messages = demoState.messages + userMsg)
            return demoState
        }
        val session = requireSession()
        apiClient.sendMessage(session.serverUrl, session.token, itemId, body)
        return fetchState(demo = false)
    }

    suspend fun submitDecision(
        demo: Boolean,
        item: WorkItem,
        decision: String,
        comment: String,
        publicConsent: Boolean
    ): AppStateResponse {
        if (decision == "revise" && comment.isBlank()) {
            throw ApiException.ValidationError("Informe a orientação antes de solicitar alteração.")
        }
        require(!item.isNotice) { "Avisos não recebem decisões." }
        if (decision == "approve" && item.isPublishAction && !publicConsent) {
            throw ApiException.ValidationError("Confirmação pública explícita é obrigatória para publicar.")
        }

        if (demo) {
            val now = DemoFixtures.nowIso()
            val updatedItems = demoState.items.map { existing ->
                if (existing.id != item.id) return@map existing
                when (decision) {
                    "approve" -> existing.copy(status = "approved", updatedAt = now)
                    "reject" -> existing.copy(status = "rejected", updatedAt = now)
                    "revise" -> existing.copy(
                        previousBody = existing.body,
                        body = existing.body + "\n\n[Ajuste solicitado na v${existing.version}: ${comment.trim()}]",
                        version = existing.version + 1,
                        digest = DemoFixtures.randomShortHash(),
                        status = "pending",
                        updatedAt = now
                    )
                    else -> existing
                }
            }
            val eventKind = when (decision) {
                "approve" -> "approved"
                "reject" -> "rejected"
                "revise" -> "revised"
                else -> decision
            }
            val newEvent = AuditEvent(
                id = "ev-${UUID.randomUUID().toString().take(8)}",
                itemId = item.id,
                kind = eventKind,
                version = if (decision == "revise") item.version + 1 else item.version,
                createdAt = now
            )
            demoState = demoState.copy(
                items = updatedItems,
                events = listOf(newEvent) + demoState.events
            )
            return demoState
        }

        val session = requireSession()
        apiClient.submitDecision(
            baseUrl = session.serverUrl,
            token = session.token,
            itemId = item.id,
            decision = DecisionRequest(
                version = item.version,
                digest = item.digest,
                decision = decision,
                comment = comment.trim(),
                requestId = UUID.randomUUID().toString(),
                publicConsent = publicConsent
            )
        )
        return fetchState(demo = false)
    }

    suspend fun createCategory(
        demo: Boolean,
        name: String,
        parent: String
    ): AppStateResponse {
        if (demo) {
            val cat = CategoryItem(
                id = "cat-${UUID.randomUUID().toString().take(8)}",
                name = name.trim(),
                parent = parent.trim(),
                muted = false,
                archived = false
            )
            demoState = demoState.copy(categories = demoState.categories + cat)
            return demoState
        }
        val session = requireSession()
        apiClient.createCategory(
            session.serverUrl,
            session.token,
            CreateCategoryRequest(name = name.trim(), parent = parent.trim())
        )
        return fetchState(demo = false)
    }

    suspend fun updateCategory(
        demo: Boolean,
        categoryId: String,
        name: String? = null,
        muted: Boolean? = null,
        archived: Boolean? = null
    ): AppStateResponse {
        if (demo) {
            demoState = demoState.copy(
                categories = demoState.categories.map { cat ->
                    if (cat.id != categoryId) cat else cat.copy(
                        name = name?.trim()?.ifBlank { cat.name } ?: cat.name,
                        muted = muted ?: cat.muted,
                        archived = archived ?: cat.archived
                    )
                }
            )
            return demoState
        }
        val session = requireSession()
        apiClient.updateCategory(
            session.serverUrl,
            session.token,
            categoryId,
            UpdateCategoryRequest(name = name, muted = muted, archived = archived)
        )
        return fetchState(demo = false)
    }

    suspend fun revokeDevice(demo: Boolean, deviceId: String): AppStateResponse {
        if (demo) {
            demoState = demoState.copy(
                devices = demoState.devices.filterNot { it.id == deviceId }
            )
            return demoState
        }
        val session = requireSession()
        apiClient.revokeDevice(session.serverUrl, session.token, deviceId)
        if (deviceId == session.deviceId) {
            clearSession()
            throw ApiException.Unauthorized("Este dispositivo foi revogado. Faça novo pareamento.")
        }
        return fetchState(demo = false)
    }

    suspend fun setPaused(demo: Boolean, paused: Boolean): AppStateResponse {
        if (demo) {
            demoState = demoState.copy(server = demoState.server.copy(paused = paused))
            return demoState
        }
        val session = requireSession()
        apiClient.setPaused(session.serverUrl, session.token, paused)
        return fetchState(demo = false)
    }

    fun getOkHttpClient() = apiClient.getOkHttpClient()

    private fun requireSession(): StoredSession {
        return sessionStore?.loadSession()
            ?: throw ApiException.Unauthorized("Nenhum dispositivo pareado.")
    }
}
