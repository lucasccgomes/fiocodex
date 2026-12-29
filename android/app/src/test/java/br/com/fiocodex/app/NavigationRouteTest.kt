package br.com.fiocodex.app

import br.com.fiocodex.app.ui.components.BottomTab
import br.com.fiocodex.app.ui.navigation.FioCodexRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationRouteTest {

    @Test
    fun roundTripsAllRoutesThroughSerialization() {
        val routes = listOf(
            FioCodexRoute.Home,
            FioCodexRoute.Tasks,
            FioCodexRoute.History,
            FioCodexRoute.Categories,
            FioCodexRoute.NewRequest("LinkedIn", "Syncra Web", "Codex"),
            FioCodexRoute.NewRequest("Projetos", "Fio|App", null),
            FioCodexRoute.AlertsSettings,
            FioCodexRoute.LinkedInHub,
            FioCodexRoute.LinkedInSubcategory("Dia a Dia"),
            FioCodexRoute.EditorialReview("item-42"),
            FioCodexRoute.DecisionReceipt("item-42"),
            FioCodexRoute.ProjectsHub,
            FioCodexRoute.ProjectDetail("FioCodex Android"),
            FioCodexRoute.TaskThread("task-9"),
            FioCodexRoute.GitGates("FioCodex Android", remoteStage = true),
            FioCodexRoute.GitGates(null, remoteStage = false),
            FioCodexRoute.AiConsumption,
            FioCodexRoute.Server,
            FioCodexRoute.PauseAutomations,
            FioCodexRoute.Resilience,
            FioCodexRoute.Pairing,
            FioCodexRoute.Devices
        )

        routes.forEach { route ->
            val serialized = route.serialize()
            assertEquals("Failed for $route ($serialized)", route, FioCodexRoute.deserialize(serialized))
        }
    }

    @Test
    fun unknownSerializedRouteReturnsNull() {
        assertNull(FioCodexRoute.deserialize("unknown_route"))
        assertNull(FioCodexRoute.deserialize(""))
    }

    @Test
    fun bottomTabMappingCoversPrimaryDestinations() {
        assertEquals(BottomTab.HOME, FioCodexRoute.Home.bottomTabOrNull())
        assertEquals(BottomTab.LINKEDIN, FioCodexRoute.LinkedInSubcategory("Syncra Web").bottomTabOrNull())
        assertEquals(BottomTab.PROJECTS, FioCodexRoute.ProjectDetail("FioCodex").bottomTabOrNull())
        assertEquals(BottomTab.AIS, FioCodexRoute.AiConsumption.bottomTabOrNull())
        assertEquals(BottomTab.SERVER, FioCodexRoute.Server.bottomTabOrNull())
        assertNull(FioCodexRoute.EditorialReview("1").bottomTabOrNull())
        assertNull(FioCodexRoute.Pairing.bottomTabOrNull())
    }
}
