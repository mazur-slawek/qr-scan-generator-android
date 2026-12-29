package software.mazur.qrezzy.composeapp.platform

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.Foundation.NSSelectorFromString
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventValueChanged
import platform.UIKit.UISegmentedControl
import platform.darwin.NSObject
import software.mazur.brutalkit.BrutalTabItem
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab
import software.mazur.qrezzy.composeapp.feature.home.LocalIosOverlayChromeVisible
import software.mazur.qrezzy.composeapp.renderPainterToOriginalUiImage

@OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
actual fun SharedTopBarButton(
    onClick: () -> Unit,
    iconPainter: Painter,
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    iconTint: Color?
) {
    val factory = IosPlatformChromeHost.createGlassIconButton
    val updater = IosPlatformChromeHost.updateGlassIconButton
    if (factory == null || updater == null) {
        BrutalTopBarButton(
            onClick = onClick,
            iconPainter = iconPainter,
            label = label,
            modifier = modifier,
            enabled = enabled,
            iconTint = iconTint
        )
        return
    }

    val currentOnClick by rememberUpdatedState(onClick)
    val isOverlayVisible = LocalIosOverlayChromeVisible.current
    val iconImage = remember(iconPainter, iconTint) {
        renderPainterToOriginalUiImage(
            painter = iconPainter,
            tint = iconTint,
            pointSize = TOP_BAR_BUTTON_ICON_POINT_SIZE
        )
    }

    Box(
        modifier = modifier
            .size(TOP_BAR_GLASS_BUTTON_SIZE)
            .semantics {
                contentDescription = label
                role = Role.Button
                if (!enabled) disabled()
                onClick(label = label) {
                    if (enabled) {
                        currentOnClick()
                        true
                    } else {
                        false
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        UIKitView(
            modifier = Modifier.requiredSize(TOP_BAR_GLASS_CONTAINER_SIZE),
            factory = {
                factory(label, iconImage, enabled) { currentOnClick() }.apply {
                    hidden = !isOverlayVisible
                }
            },
            update = { view ->
                view.hidden = !isOverlayVisible
                updater(view, label, iconImage, enabled) { currentOnClick() }
            },
            properties = UIKitInteropProperties(
                isNativeAccessibilityEnabled = false,
                placedAsOverlay = true
            )
        )
    }
}

@OptIn(ExperimentalForeignApi::class, ExperimentalComposeUiApi::class)
@Composable
actual fun SharedHistoryFilterTabs(
    tabs: List<BrutalTabItem<SharedHistoryTab>>,
    selectedKey: SharedHistoryTab,
    onSelect: (SharedHistoryTab) -> Unit,
    enabled: Boolean,
    modifier: Modifier
) {
    val currentTabs by rememberUpdatedState(tabs)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val isOverlayVisible = LocalIosOverlayChromeVisible.current
    val selectedIndex = tabs.indexOfFirst { it.key == selectedKey }.coerceAtLeast(0)
    val changeHandler = remember {
        IosSegmentedControlTarget { index ->
            val target = currentTabs.getOrNull(index) ?: return@IosSegmentedControlTarget
            currentOnSelect(target.key)
        }
    }

    UIKitView(
        modifier = modifier
            .fillMaxWidth()
            .height(SEGMENTED_CONTROL_HEIGHT),
        factory = {
            UISegmentedControl(items = tabs.map { it.label }).apply {
                opaque = false
                backgroundColor = UIColor.clearColor
                hidden = !isOverlayVisible
                selectedSegmentIndex = selectedIndex.toLong()
                setEnabled(enabled)
                addTarget(
                    target = changeHandler,
                    action = NSSelectorFromString("onSegmentChanged:"),
                    forControlEvents = UIControlEventValueChanged
                )
            }
        },
        update = { control ->
            control.hidden = !isOverlayVisible
            if (control.numberOfSegments.toInt() != tabs.size) {
                control.removeAllSegments()
                tabs.forEachIndexed { index, item ->
                    control.insertSegmentWithTitle(item.label, atIndex = index.toULong(), animated = false)
                }
            } else {
                tabs.forEachIndexed { index, item ->
                    if (control.titleForSegmentAtIndex(index.toULong()) != item.label) {
                        control.setTitle(item.label, forSegmentAtIndex = index.toULong())
                    }
                }
            }
            if (control.selectedSegmentIndex.toInt() != selectedIndex) {
                control.selectedSegmentIndex = selectedIndex.toLong()
            }
            control.setEnabled(enabled)
        },
        properties = UIKitInteropProperties(
            isNativeAccessibilityEnabled = true,
            placedAsOverlay = true
        )
    )
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class IosSegmentedControlTarget(private val onIndexChanged: (Int) -> Unit) : NSObject() {
    @Suppress("unused")
    @ObjCAction
    fun onSegmentChanged(sender: UISegmentedControl) {
        val index = sender.selectedSegmentIndex.toInt()
        if (index >= 0) {
            onIndexChanged(index)
        }
    }
}

private val TOP_BAR_GLASS_BUTTON_SIZE = 46.dp
private val TOP_BAR_GLASS_CONTAINER_SIZE = 74.dp
private const val TOP_BAR_BUTTON_ICON_POINT_SIZE = 24
private val SEGMENTED_CONTROL_HEIGHT = 38.dp
