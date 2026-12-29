package software.mazur.qrezzy.composeapp

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import platform.UIKit.UIImage
import software.mazur.qrezzy.composeapp.feature.home.SharedHomeTab
import software.mazur.qrezzy.domain.settings.model.AppTheme

enum class IosAppearanceMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class IosNativeTabItem(val title: String, val icon: UIImage?, val selectedIconColorArgb: Long)

data class IosNativeTabBarState(
    val isHomeVisible: Boolean = false,
    val selectedTabIndex: Int = SharedHomeTab.SCAN.ordinal,
    val appearanceMode: IosAppearanceMode = IosAppearanceMode.SYSTEM,
    val tabItems: List<IosNativeTabItem> = emptyList()
)

class IosTabBarHostBridge {
    private val _tabSelectionRequests = MutableSharedFlow<SharedHomeTab>(extraBufferCapacity = 8)
    internal val tabSelectionRequests: SharedFlow<SharedHomeTab> = _tabSelectionRequests.asSharedFlow()

    private var currentState: IosNativeTabBarState = IosNativeTabBarState()

    val tabCount: Int = SharedHomeTab.entries.size

    var onStateChanged: ((IosNativeTabBarState) -> Unit)? = null
        set(value) {
            field = value
            value?.invoke(currentState)
        }

    fun onNativeTabTapped(index: Int) {
        val tab = SharedHomeTab.entries.getOrNull(index) ?: return
        _tabSelectionRequests.tryEmit(tab)
    }

    internal fun updateHomeVisibility(isHomeVisible: Boolean) {
        updateState { it.copy(isHomeVisible = isHomeVisible) }
    }

    internal fun updateSelectedTab(tab: SharedHomeTab) {
        updateState { it.copy(selectedTabIndex = tab.ordinal) }
    }

    internal fun updateTheme(theme: AppTheme) {
        val mode = when (theme) {
            AppTheme.SYSTEM -> IosAppearanceMode.SYSTEM
            AppTheme.LIGHT -> IosAppearanceMode.LIGHT
            AppTheme.DARK -> IosAppearanceMode.DARK
        }
        updateState { it.copy(appearanceMode = mode) }
    }

    internal fun updateTabItems(tabItems: List<IosNativeTabItem>) {
        updateState { it.copy(tabItems = tabItems) }
    }

    private fun updateState(transform: (IosNativeTabBarState) -> IosNativeTabBarState) {
        val next = transform(currentState)
        if (next == currentState) return
        currentState = next
        onStateChanged?.invoke(next)
    }
}
