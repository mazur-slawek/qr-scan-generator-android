package software.mazur.qrezzy.composeapp.feature.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize

val LocalHomeTopBarOverlayPadding = compositionLocalOf { 0.dp }
val LocalHomeBottomBarOverlayPadding = compositionLocalOf { 0.dp }
val LocalUseIosGlassChrome = compositionLocalOf { false }
val LocalIosOverlayChromeVisible = compositionLocalOf { true }

@Stable
interface SharedHomeTabScope {
    val reselectTick: Int

    fun selectTab(tab: SharedHomeTab)
}

@Suppress("LongParameterList")
@Composable
fun SharedHomeScreen(
    tabContent: Map<SharedHomeTab, @Composable SharedHomeTabScope.() -> Unit>,
    modifier: Modifier = Modifier,
    initialTab: SharedHomeTab = SharedHomeTab.SCAN,
    showBottomBar: Boolean = true,
    externalTabRequests: Flow<SharedHomeTab>? = null,
    onSelectedTabChanged: ((SharedHomeTab) -> Unit)? = null
) {
    val registeredTabs = tabContent.keys
    var savedTabName by rememberSaveable { mutableStateOf(initialTab.name) }
    val controller = remember(registeredTabs) {
        val restoredTab = SharedHomeTab.entries.firstOrNull { it.name == savedTabName } ?: initialTab
        SharedHomeController(
            registeredTabs = registeredTabs,
            initialTab = restoredTab
        )
    }
    val uiState by controller.uiState.collectAsState()
    val saveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(uiState.selectedTab, onSelectedTabChanged) {
        savedTabName = uiState.selectedTab.name
        onSelectedTabChanged?.invoke(uiState.selectedTab)
    }

    LaunchedEffect(controller, externalTabRequests) {
        externalTabRequests?.collect(controller::onTabSelected)
    }

    Scaffold(
        modifier = modifier,
        bottomBar = {
            if (showBottomBar) {
                SharedHomeTabBar(
                    tabs = uiState.availableTabs,
                    selectedTab = uiState.selectedTab,
                    onTabSelected = controller::onTabSelected
                )
            }
        }
    ) { innerPadding ->
        val selectedTab = uiState.selectedTab
        val reselectTick = uiState.reselectTickFor(selectedTab)
        val tabScope = remember(controller, reselectTick) {
            object : SharedHomeTabScope {
                override val reselectTick: Int = reselectTick

                override fun selectTab(tab: SharedHomeTab) {
                    controller.onTabSelected(tab)
                }
            }
        }

        val layoutDirection = LocalLayoutDirection.current
        val useIosGlassChrome = !showBottomBar
        val topOverlayPadding = if (useIosGlassChrome) innerPadding.calculateTopPadding() else 0.dp
        val bottomOverlayPadding = if (useIosGlassChrome) innerPadding.calculateBottomPadding() else 0.dp
        val contentPaddingModifier = if (showBottomBar) {
            Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        } else {
            Modifier.padding(
                start = innerPadding.calculateStartPadding(layoutDirection),
                end = innerPadding.calculateEndPadding(layoutDirection)
            )
        }

        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(
                LocalHomeTopBarOverlayPadding provides topOverlayPadding,
                LocalHomeBottomBarOverlayPadding provides bottomOverlayPadding,
                LocalUseIosGlassChrome provides useIosGlassChrome
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(contentPaddingModifier)
                ) {
                    saveableStateHolder.SaveableStateProvider(key = selectedTab.name) {
                        tabContent[selectedTab]?.invoke(tabScope)
                    }
                }
            }

            if (!showBottomBar && bottomOverlayPadding > 0.dp) {
                val backgroundColor = MaterialTheme.colorScheme.background
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(bottomOverlayPadding + SharedHomeScreenDefaults.NativeOverlay.scrimExtraHeight)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                SharedHomeScreenDefaults.NativeOverlay.MID_STOP to
                                    backgroundColor.copy(alpha = SharedHomeScreenDefaults.NativeOverlay.MID_ALPHA),
                                1.0f to backgroundColor.copy(alpha = SharedHomeScreenDefaults.NativeOverlay.BOTTOM_ALPHA)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun SharedHomeTabBar(tabs: List<SharedHomeTab>, selectedTab: SharedHomeTab, onTabSelected: (SharedHomeTab) -> Unit) {
    val isKeyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    AnimatedVisibility(visible = !isKeyboardVisible, enter = fadeIn(), exit = ExitTransition.None) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = SharedHomeScreenDefaults.NavigationBar.tonalElevation,
            modifier = Modifier.shadow(elevation = SharedHomeScreenDefaults.NavigationBar.shadowElevation)
        ) {
            tabs.forEach { tab ->
                val title = stringResource(tab.titleRes)
                val isSelected = selectedTab == tab
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = tab.selectedIconColor,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = tab.indicatorColor,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledIconColor = MaterialTheme.colorScheme.surfaceTint,
                        disabledTextColor = MaterialTheme.colorScheme.surfaceTint
                    ),
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.size(BrutalIconSize.Size24)
                        )
                    },
                    label = {
                        Text(
                            text = title,
                            maxLines = SharedHomeScreenDefaults.Label.MAX_LINES,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = SharedHomeScreenDefaults.Label.horizontalPadding)
                        )
                    }
                )
            }
        }
    }
}

private object SharedHomeScreenDefaults {
    object NavigationBar {
        val shadowElevation = 12.dp
        val tonalElevation = 0.dp
    }

    object Label {
        const val MAX_LINES = 1
        val horizontalPadding = 7.dp
    }

    object NativeOverlay {
        val scrimExtraHeight = 22.dp
        const val MID_STOP = 0.35f
        const val MID_ALPHA = 0.72f
        const val BOTTOM_ALPHA = 0.88f
    }
}
