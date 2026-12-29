package software.mazur.qrezzy.composeapp.feature.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SharedHomeControllerTest {
    @Test
    fun `should preserve canonical tab order regardless of registration order`() {
        val controller = SharedHomeController(
            registeredTabs = setOf(
                SharedHomeTab.SETTINGS,
                SharedHomeTab.HISTORY,
                SharedHomeTab.GENERATE,
                SharedHomeTab.SCAN
            )
        )

        assertEquals(
            listOf(
                SharedHomeTab.SCAN,
                SharedHomeTab.GENERATE,
                SharedHomeTab.HISTORY,
                SharedHomeTab.SETTINGS
            ),
            controller.uiState.value.availableTabs
        )
    }

    @Test
    fun `should default to scan when all tabs are registered`() {
        val controller = SharedHomeController(registeredTabs = SharedHomeTab.entries.toSet())

        assertEquals(SharedHomeTab.SCAN, controller.uiState.value.selectedTab)
        assertEquals(0, controller.uiState.value.reselectTickFor(SharedHomeTab.SCAN))
    }

    @Test
    fun `should fall back to first available tab when initial tab is not registered`() {
        val controller = SharedHomeController(
            registeredTabs = setOf(SharedHomeTab.HISTORY),
            initialTab = SharedHomeTab.SCAN
        )

        assertEquals(listOf(SharedHomeTab.HISTORY), controller.uiState.value.availableTabs)
        assertEquals(SharedHomeTab.HISTORY, controller.uiState.value.selectedTab)
    }

    @Test
    fun `should switch selected tab without incrementing reselect count`() {
        val controller = SharedHomeController(registeredTabs = SharedHomeTab.entries.toSet())

        controller.onTabSelected(SharedHomeTab.HISTORY)
        assertEquals(SharedHomeTab.HISTORY, controller.uiState.value.selectedTab)
        assertEquals(0, controller.uiState.value.reselectTickFor(SharedHomeTab.HISTORY))

        controller.onTabSelected(SharedHomeTab.SETTINGS)
        assertEquals(SharedHomeTab.SETTINGS, controller.uiState.value.selectedTab)
        assertEquals(0, controller.uiState.value.reselectTickFor(SharedHomeTab.SETTINGS))
    }

    @Test
    fun `should increment reselect count when tapping already selected tab`() {
        val controller = SharedHomeController(
            registeredTabs = setOf(SharedHomeTab.HISTORY, SharedHomeTab.SETTINGS),
            initialTab = SharedHomeTab.HISTORY
        )

        controller.onTabSelected(SharedHomeTab.HISTORY)
        assertEquals(SharedHomeTab.HISTORY, controller.uiState.value.selectedTab)
        assertEquals(1, controller.uiState.value.reselectTickFor(SharedHomeTab.HISTORY))

        controller.onTabSelected(SharedHomeTab.HISTORY)
        assertEquals(2, controller.uiState.value.reselectTickFor(SharedHomeTab.HISTORY))
        assertEquals(0, controller.uiState.value.reselectTickFor(SharedHomeTab.SETTINGS))
    }

    @Test
    fun `should ignore unregistered tab selection`() {
        val controller = SharedHomeController(
            registeredTabs = setOf(SharedHomeTab.HISTORY),
            initialTab = SharedHomeTab.HISTORY
        )

        controller.onTabSelected(SharedHomeTab.SCAN)
        controller.onTabSelected(SharedHomeTab.GENERATE)
        controller.onTabSelected(SharedHomeTab.SETTINGS)

        assertEquals(SharedHomeTab.HISTORY, controller.uiState.value.selectedTab)
        assertEquals(0, controller.uiState.value.reselectTickFor(SharedHomeTab.HISTORY))
    }

    @Test
    fun `should reject empty registered tabs`() {
        assertFailsWith<IllegalArgumentException> {
            SharedHomeController(registeredTabs = emptySet())
        }
    }
}
