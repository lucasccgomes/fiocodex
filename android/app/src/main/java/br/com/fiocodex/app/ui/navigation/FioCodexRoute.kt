package br.com.fiocodex.app.ui.navigation

import br.com.fiocodex.app.ui.components.BottomTab

sealed interface FioCodexRoute {
    data object Home : FioCodexRoute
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
        Home, History, Categories, AlertsSettings -> BottomTab.HOME
        LinkedInHub, is LinkedInSubcategory -> BottomTab.LINKEDIN
        ProjectsHub, is ProjectDetail -> BottomTab.PROJECTS
        AiConsumption -> BottomTab.AIS
        Server -> BottomTab.SERVER
        else -> null
    }
}
