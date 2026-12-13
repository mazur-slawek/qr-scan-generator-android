package software.mazur.qrezzy.composeapp.platform

import androidx.compose.foundation.layout.Box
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
import kotlinx.cinterop.ExperimentalForeignApi
import software.mazur.brutalkit.BrutalTopBarButton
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

private val TOP_BAR_GLASS_BUTTON_SIZE = 46.dp
private val TOP_BAR_GLASS_CONTAINER_SIZE = 74.dp
private const val TOP_BAR_BUTTON_ICON_POINT_SIZE = 24
