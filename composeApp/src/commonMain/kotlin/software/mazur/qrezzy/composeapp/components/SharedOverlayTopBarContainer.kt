package software.mazur.qrezzy.composeapp.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeTopBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalUseIosGlassChrome

/**
 * Hosts a screen top bar and its body content.
 *
 * On Android it keeps the classic stacked `Column { topBar(); content(0.dp) }` layout.
 * On iOS (Liquid Glass chrome) the top bar floats above edge-to-edge scrolling content with a
 * semi-transparent gradient in the screen's background color, passing the measured header height
 * to [content] so scrollable lists start below the header and glide smoothly underneath it.
 */
@Composable
internal fun SharedOverlayTopBarContainer(
    horizontalPadding: Dp,
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    defaultHeaderHeight: Dp = OverlayTopBarDefaults.defaultTopBarHeight,
    content: @Composable (topContentPadding: Dp) -> Unit
) {
    val useGlassChrome = LocalUseIosGlassChrome.current
    val backgroundColor = MaterialTheme.colorScheme.background
    if (!useGlassChrome) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(horizontal = horizontalPadding)
        ) {
            topBar()
            content(0.dp)
        }
        return
    }

    val statusBarPadding = LocalHomeTopBarOverlayPadding.current
    val density = LocalDensity.current
    var measuredHeaderHeight by remember { mutableStateOf(defaultHeaderHeight) }
    val totalTopPadding = statusBarPadding + measuredHeaderHeight

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizontalPadding)
        ) {
            content(totalTopPadding)
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(totalTopPadding + OverlayTopBarDefaults.scrimFadeHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to backgroundColor.copy(alpha = OverlayTopBarDefaults.TOP_ALPHA),
                        OverlayTopBarDefaults.MID_STOP to backgroundColor.copy(alpha = OverlayTopBarDefaults.MID_ALPHA),
                        1.0f to Color.Transparent
                    )
                )
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = statusBarPadding, start = horizontalPadding, end = horizontalPadding)
                .onSizeChanged { size ->
                    val heightDp = with(density) { size.height.toDp() }
                    if (heightDp > 0.dp) {
                        measuredHeaderHeight = heightDp
                    }
                }
        ) {
            topBar()
        }
    }
}

private object OverlayTopBarDefaults {
    val defaultTopBarHeight = 60.dp
    val scrimFadeHeight = 24.dp
    const val TOP_ALPHA = 0.96f
    const val MID_STOP = 0.78f
    const val MID_ALPHA = 0.80f
}
