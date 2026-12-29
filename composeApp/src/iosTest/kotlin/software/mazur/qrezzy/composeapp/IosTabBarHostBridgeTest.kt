package software.mazur.qrezzy.composeapp

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.domain.settings.model.AppTheme

@OptIn(ExperimentalCoroutinesApi::class)
class IosTabBarHostBridgeTest {
    @Test
    fun `should publish home visibility selected tab appearance mode and tab items`() {
        val bridge = IosTabBarHostBridge()
        val states = mutableListOf<IosNativeTabBarState>()
        bridge.onStateChanged = { states += it }

        assertEquals(IosAppearanceMode.SYSTEM, states.first().appearanceMode)

        val items = listOf(
            IosNativeTabItem(title = "Skanuj", icon = null, selectedIconColorArgb = 0xFFF54081L),
            IosNativeTabItem(title = "Generuj", icon = null, selectedIconColorArgb = 0xFF7A3DE0L),
            IosNativeTabItem(title = "Historia", icon = null, selectedIconColorArgb = 0xFF25AD67L),
            IosNativeTabItem(title = "Ustawienia", icon = null, selectedIconColorArgb = 0xFFFFE66DL)
        )

        bridge.updateHomeVisibility(true)
        bridge.updateSelectedTab(SharedHomeTab.HISTORY)
        bridge.updateTheme(AppTheme.DARK)
        bridge.updateTabItems(items)

        val latest = states.last()
        assertEquals(true, latest.isHomeVisible)
        assertEquals(SharedHomeTab.HISTORY.ordinal, latest.selectedTabIndex)
        assertEquals(IosAppearanceMode.DARK, latest.appearanceMode)
        assertEquals(items, latest.tabItems)
        assertEquals(SharedHomeTab.entries.size, bridge.tabCount)

        bridge.updateTheme(AppTheme.LIGHT)
        assertEquals(IosAppearanceMode.LIGHT, states.last().appearanceMode)

        bridge.updateTheme(AppTheme.SYSTEM)
        assertEquals(IosAppearanceMode.SYSTEM, states.last().appearanceMode)
    }

    @Test
    fun `should emit native tab taps including active reselection and ignore out-of-range indices`() = runTest {
        val bridge = IosTabBarHostBridge()
        val taps = mutableListOf<SharedHomeTab>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            bridge.tabSelectionRequests.collect { taps += it }
        }

        bridge.onNativeTabTapped(SharedHomeTab.GENERATE.ordinal)
        bridge.onNativeTabTapped(SharedHomeTab.GENERATE.ordinal)
        bridge.onNativeTabTapped(-1)
        bridge.onNativeTabTapped(99)

        assertEquals(listOf(SharedHomeTab.GENERATE, SharedHomeTab.GENERATE), taps)
    }
}
