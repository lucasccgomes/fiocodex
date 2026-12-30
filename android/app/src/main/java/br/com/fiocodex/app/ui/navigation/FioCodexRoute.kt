package br.com.fiocodex.app.ui.navigation

import br.com.fiocodex.app.ui.components.BottomTab

sealed interface FioCodexRoute {
    data object Home : FioCodexRoute
    data class Notices(val id: String = "") : FioCodexRoute
    data object Tasks : FioCodexRoute
    data class Decisions(val publication: Boolean) : FioCodexRoute
    data object History : FioCodexRoute
    data object Categories : FioCodexRoute
    data class NewRequest(val initialCategory: String = "LinkedIn", val initialSubcategory: String = "Syncra Web", val initialModel: String? = null) : FioCodexRoute
    data object AlertsSettings : FioCodexRoute

    data object LinkedInHub : FioCodexRoute
    data class LinkedInSubcategory(val subcategory: String) : FioCodexRoute
    data class EditorialReview(val itemId: String) : FioCodexRoute
    data class DecisionReceipt(val itemId: String) : FioCodexRoute

    data object ProjectsHub : FioCodexRoute
    data class ProjectDetail(val projectName: String) : FioCodexRoute
    data class TaskThread(val itemId: String) : FioCodexRoute
    data class GitGates(val projectName: String?, val remoteStage: Boolean = false) : FioCodexRoute

    data object AiConsumption : FioCodexRoute
    data object Server : FioCodexRoute
    data object PauseAutomations : FioCodexRoute
    data object Resilience : FioCodexRoute

    data object Pairing : FioCodexRoute
    data object Devices : FioCodexRoute

    fun bottomTabOrNull(): BottomTab? = when (this) {
        Home, Tasks, History, Categories, AlertsSettings -> BottomTab.HOME
        LinkedInHub, is LinkedInSubcategory -> BottomTab.LINKEDIN
        ProjectsHub, is ProjectDetail -> BottomTab.PROJECTS
        AiConsumption -> BottomTab.AIS
        Server -> BottomTab.SERVER
        else -> null
    }

    fun serialize(): String = when (this) {
        Home -> "home"
        is Notices -> "notices|$id"
        Tasks -> "tasks"
        is Decisions -> "decisions|$publication"
        History -> "history"
        Categories -> "categories"
        is NewRequest -> listOf("new_request", encodePart(initialCategory), encodePart(initialSubcategory), encodePart(initialModel.orEmpty())).joinToString("|")
        AlertsSettings -> "alerts_settings"
        LinkedInHub -> "linkedin_hub"
        is LinkedInSubcategory -> "linkedin_sub|${encodePart(subcategory)}"
        is EditorialReview -> "editorial_review|${encodePart(itemId)}"
        is DecisionReceipt -> "decision_receipt|${encodePart(itemId)}"
        ProjectsHub -> "projects_hub"
        is ProjectDetail -> "project_detail|${encodePart(projectName)}"
        is TaskThread -> "task_thread|${encodePart(itemId)}"
        is GitGates -> "git_gates|${encodePart(projectName.orEmpty())}|${if (remoteStage) "1" else "0"}"
        AiConsumption -> "ai_consumption"
        Server -> "server"
        PauseAutomations -> "pause_automations"
        Resilience -> "resilience"
        Pairing -> "pairing"
        Devices -> "devices"
    }

    companion object {
        private fun encodePart(value: String): String =
            value.replace("%", "%25").replace("|", "%7C")

        private fun decodePart(value: String): String =
            value.replace("%7C", "|").replace("%25", "%")

        fun deserialize(raw: String): FioCodexRoute? {
            val parts = raw.split("|")
            return when (parts.firstOrNull()) {
                "home" -> Home
                "notices" -> Notices(parts.getOrNull(1).orEmpty())
                "tasks" -> Tasks
                "decisions" -> Decisions(parts.getOrNull(1) == "true")
                "history" -> History
                "categories" -> Categories
                "new_request" -> NewRequest(
                    initialCategory = parts.getOrNull(1)?.let(::decodePart)?.ifBlank { "LinkedIn" } ?: "LinkedIn",
                    initialSubcategory = parts.getOrNull(2)?.let(::decodePart) ?: "Syncra Web",
                    initialModel = parts.getOrNull(3)?.let(::decodePart)?.ifBlank { null }
                )
                "alerts_settings" -> AlertsSettings
                "linkedin_hub" -> LinkedInHub
                "linkedin_sub" -> parts.getOrNull(1)?.let(::decodePart)?.let(::LinkedInSubcategory)
                "editorial_review" -> parts.getOrNull(1)?.let(::decodePart)?.let(::EditorialReview)
                "decision_receipt" -> parts.getOrNull(1)?.let(::decodePart)?.let(::DecisionReceipt)
                "projects_hub" -> ProjectsHub
                "project_detail" -> parts.getOrNull(1)?.let(::decodePart)?.let(::ProjectDetail)
                "task_thread" -> parts.getOrNull(1)?.let(::decodePart)?.let(::TaskThread)
                "git_gates" -> GitGates(
                    projectName = parts.getOrNull(1)?.let(::decodePart)?.ifBlank { null },
                    remoteStage = parts.getOrNull(2) == "1"
                )
                "ai_consumption" -> AiConsumption
                "server" -> Server
                "pause_automations" -> PauseAutomations
                "resilience" -> Resilience
                "pairing" -> Pairing
                "devices" -> Devices
                else -> null
            }
        }
    }
}
