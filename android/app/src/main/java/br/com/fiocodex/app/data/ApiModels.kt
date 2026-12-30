package br.com.fiocodex.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class HealthResponse(
    val ok: Boolean = false
)

@Serializable
data class PairingQrPayload(
    val url: String = "",
    val code: String = ""
)

@Serializable
data class PairRequest(
    val code: String,
    val name: String = "Android"
)

@Serializable
data class PairResponse(
    val token: String,
    @SerialName("device_id") val deviceId: String,
    @SerialName("expires_at") val expiresAt: String = ""
)

@Serializable
data class TaskStep(val label: String, val at: Long)

@Serializable
data class ScheduledTask(
    val at: Long,
    val deadline: Long,
    val title: String,
    val state: String,
    val approval: String,
    val reason: String = "",
    val itemId: String? = null,
    val steps: List<TaskStep> = emptyList(),
    val occurrenceId: String = "",
    val publication: Boolean = false,
    val category: String = "",
    val summary: String = "",
    val result: String = "",
    val startedAt: Long? = null,
    val finishedAt: Long? = null,
    val publishedUrl: String = "",
    val recovered: Boolean = false,
    val environment: String = "",
    val recurrence: String = "",
    val reportId: String? = null,
    val originalAt: Long? = null,
    val replacementAt: Long? = null
)

@Serializable
data class AppStateResponse(
    val tasks: List<ScheduledTask> = emptyList(),
    val scheduleOnline: Boolean = false,
    val linuxOffline: Boolean = false,
    val items: List<WorkItem> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val devices: List<DeviceItem> = emptyList(),
    val models: List<ModelUsage> = emptyList(),
    val events: List<AuditEvent> = emptyList(),
    val messages: List<ItemMessage> = emptyList(),
    val server: ServerStatus = ServerStatus()
)

@Serializable
data class WorkItem(
    val id: String,
    val category: String = "",
    val subcategory: String = "",
    val title: String = "",
    val body: String = "",
    val model: String? = null,
    val action: String = "chat",
    val target: String? = null,
    val status: String = "request",
    val version: Int = 1,
    val digest: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("previous_body") val previousBody: String? = null,
    val media: List<String> = emptyList(),
    val branch: String? = null,
    val diff: String? = null,
    val notice: Boolean? = null,
    val noticeAt: String? = null,
    val noticeActive: Boolean = false,
    val archived: Boolean = false,
    val resolved: Boolean = false,
    val seen: Boolean = false,
    val reviewPhase: String = ""
) {
    val isNotice get() = notice ?: (action == "plan" && target == "Somente ciência")
    val isFailure get() = isNotice && category == "Automações" && subcategory == "Falhas"
    val summaryText get() = if (isNotice) body.substringBefore("\n\nComente para pedir uma análise").substringBefore("\n\nAviso informativo.") else body
    val actionName get() = when (action.lowercase()) {
        "plan" -> if (category == "LinkedIn") "Alteração de perfil" else "Plano"
        "edit" -> "Edição de arquivos"
        "commit" -> "Registro local"
        "push" -> "Envio ao repositório"
        "pr" -> "Pedido de integração"
        "deploy" -> "Implantação"
        "publish" -> "Publicação"
        "review" -> "Revisão"
        else -> "Solicitação"
    }
    val effect get() = when (action.lowercase()) {
        "plan" -> if (category == "LinkedIn") "Autoriza a alteração de perfil descrita." else "Autoriza apenas o plano descrito. Os arquivos ficam intactos."
        "edit" -> "Permite editar os arquivos descritos. Registrar ou enviar exige outra autorização."
        "commit" -> "Permite registrar a versão localmente, sem enviá-la ao repositório remoto."
        "push" -> "Permite enviar as alterações ao repositório remoto. Automações do destino podem iniciar."
        "pr" -> "Permite abrir um pedido de integração. A aprovação não inclui mesclar o código."
        "deploy" -> "Permite instalar a versão no ambiente indicado."
        "publish" -> "Autoriza publicar esta versão no destino indicado."
        else -> "Autoriza somente a solicitação descrita nesta versão."
    }

    val canDecide: Boolean
        get() = !isNotice && status.equals("pending", ignoreCase = true)

    val isPublishAction: Boolean
        get() = !isNotice && action.equals("publish", ignoreCase = true)

    val isGitAction: Boolean
        get() = !isNotice && !(category == "LinkedIn" && action == "plan") && action.lowercase() in setOf("plan", "edit", "commit", "push", "pr", "deploy")

    val isSensitiveAction: Boolean
        get() = action.lowercase() in setOf("publish", "push", "pr", "deploy")

    val versionLabel: String
        get() = "v$version"

    val shortDigest: String
        get() = if (digest.isBlank()) "sem-hash" else "#${digest.take(8)}"
}

@Serializable
data class CategoryItem(
    val id: String,
    val name: String,
    val parent: String = "",
    val muted: Boolean = false,
    val archived: Boolean = false
)

@Serializable
data class DeviceItem(
    val id: String,
    val name: String,
    val current: Boolean = false,
    @SerialName("expires_at") val expiresAt: String = ""
)

@Serializable
data class ProjectUsage(
    val project: String,
    val calls: Long? = null,
    val tokens: Long? = null
)

@Serializable
data class ModelUsage(
    val name: String,
    val status: String = "unknown",
    @SerialName("calls_today") val callsToday: Long? = null,
    @SerialName("tokens_today") val tokensToday: Long? = null,
    @SerialName("calls_month") val callsMonth: Long? = null,
    @SerialName("tokens_month") val tokensMonth: Long? = null,
    @SerialName("quota_percent") val quotaPercent: Double? = null,
    @SerialName("reset_at") val resetAt: String? = null,
    val projects: List<ProjectUsage> = emptyList(),
    val provider: String? = null,
    @SerialName("free_used") val freeUsed: Long? = null,
    @SerialName("free_limit") val freeLimit: Long? = null
)

@Serializable
data class AuditEvent(
    val id: String,
    @SerialName("item_id") val itemId: String? = null,
    val kind: String = "",
    val version: Int? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ItemMessage(
    val id: String,
    @SerialName("item_id") val itemId: String,
    val body: String,
    val author: String = "",
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class ServerStatus(
    val paused: Boolean = false,
    @SerialName("cpu_percent") val cpuPercent: Double? = null,
    @SerialName("ram_percent") val ramPercent: Double? = null,
    @SerialName("disk_percent") val diskPercent: Double? = null,
    val queued: Int? = null,
    val services: List<String> = emptyList()
)

@Serializable
data class CreateItemRequest(
    val category: String,
    val subcategory: String,
    val title: String,
    val body: String,
    val model: String
)

@Serializable
data class CreateMessageRequest(
    val body: String
)

@Serializable
data class DecisionRequest(
    val version: Int,
    val digest: String,
    val decision: String,
    val comment: String = "",
    @SerialName("request_id") val requestId: String,
    @SerialName("public_consent") val publicConsent: Boolean = false
)

@Serializable
data class CreateCategoryRequest(
    val name: String,
    val parent: String = ""
)

@Serializable
data class UpdateCategoryRequest(
    val name: String? = null,
    val muted: Boolean? = null,
    val archived: Boolean? = null
)

@Serializable
data class PauseRequest(
    val paused: Boolean
)

@Serializable
data class ApiErrorEnvelope(
    val detail: String? = null
)

enum class ThemePreference(val storageValue: String, val label: String) {
    SYSTEM("system", "Automático"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro");

    companion object {
        fun fromStorage(value: String?): ThemePreference =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}
