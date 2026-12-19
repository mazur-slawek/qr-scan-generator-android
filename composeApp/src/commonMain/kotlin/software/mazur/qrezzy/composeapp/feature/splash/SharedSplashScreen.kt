package software.mazur.qrezzy.composeapp.feature.splash

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAnimatedBackground
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_launch
import software.mazur.qrezzy.composeapp.components.SharedKeyboardArrowRight
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_qrezzy_logo
import software.mazur.qrezzy.composeapp.resources.button_get_started
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.splash_error_description
import software.mazur.qrezzy.composeapp.resources.splash_error_title

@Composable
fun SharedSplashScreen(uiState: SharedSplashUiState, isDarkTheme: Boolean, onGetStartedClick: () -> Unit, modifier: Modifier = Modifier) {
    var isButtonVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(SharedSplashScreenDefaults.Animation.BUTTON_APPEAR_DELAY_MILLIS.milliseconds)
        isButtonVisible = true
    }

    val buttonAlpha by animateFloatAsState(
        targetValue = if (isButtonVisible) {
            SharedSplashScreenDefaults.Animation.VISIBLE_ALPHA
        } else {
            SharedSplashScreenDefaults.Animation.HIDDEN_ALPHA
        },
        animationSpec = tween(durationMillis = SharedSplashScreenDefaults.Animation.BUTTON_ANIMATION_DURATION_MILLIS),
        label = SharedSplashScreenDefaults.Animation.BUTTON_ALPHA_LABEL
    )
    val buttonOffsetY by animateDpAsState(
        targetValue = if (isButtonVisible) {
            SharedSplashScreenDefaults.Animation.finalButtonOffsetY
        } else {
            SharedSplashScreenDefaults.Animation.initialButtonOffsetY
        },
        animationSpec = tween(durationMillis = SharedSplashScreenDefaults.Animation.BUTTON_ANIMATION_DURATION_MILLIS),
        label = SharedSplashScreenDefaults.Animation.BUTTON_OFFSET_Y_LABEL
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center
    ) {
        BrutalAnimatedBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = SharedSplashScreenDefaults.Layout.contentHorizontalPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(SharedSplashScreenDefaults.Layout.BRANDING_WEIGHT),
                verticalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(BrutalResources.drawable.qrezzy_mascot_launch),
                    contentDescription = stringResource(QrezzyRes.string.accessibility_qrezzy_logo),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(SharedSplashScreenDefaults.Layout.MASCOT_ASPECT_RATIO)
                )

                Spacer(modifier = Modifier.height(SharedSplashScreenDefaults.Layout.brandingSpacing))

                SharedQrezzyBranding(isDarkTheme = isDarkTheme)
            }

            if (uiState is SharedSplashUiState.Error) {
                BrutalNotice(
                    title = stringResource(QrezzyRes.string.splash_error_title),
                    description = stringResource(QrezzyRes.string.splash_error_description)
                )
                Spacer(modifier = Modifier.height(SharedSplashScreenDefaults.Layout.errorNoticeSpacing))
            }

            val buttonText = if (uiState is SharedSplashUiState.Error) {
                stringResource(QrezzyRes.string.common_retry)
            } else {
                stringResource(QrezzyRes.string.button_get_started)
            }

            BrutalButton(
                text = buttonText,
                onClick = onGetStartedClick,
                enabled = isButtonVisible && uiState !is SharedSplashUiState.Checking,
                rightIcon = SharedKeyboardArrowRight,
                modifier = Modifier
                    .alpha(buttonAlpha)
                    .offset(y = buttonOffsetY)
                    .padding(bottom = SharedSplashScreenDefaults.Layout.buttonBottomPadding)
            )
        }
    }
}

private object SharedSplashScreenDefaults {
    object Layout {
        const val BRANDING_WEIGHT = 1f
        const val MASCOT_ASPECT_RATIO = 1024f / 634f
        val contentHorizontalPadding = BrutalSpacing.Space16
        val brandingSpacing = BrutalSpacing.Space32
        val errorNoticeSpacing = BrutalSpacing.Space16
        val buttonBottomPadding = 70.dp
    }

    object Animation {
        const val BUTTON_APPEAR_DELAY_MILLIS = 1_100
        const val BUTTON_ANIMATION_DURATION_MILLIS = 700
        const val VISIBLE_ALPHA = 1f
        const val HIDDEN_ALPHA = 0f
        val initialButtonOffsetY = 32.dp
        val finalButtonOffsetY = 0.dp
        const val BUTTON_ALPHA_LABEL = "splash_button_alpha"
        const val BUTTON_OFFSET_Y_LABEL = "splash_button_offset_y"
    }
}
