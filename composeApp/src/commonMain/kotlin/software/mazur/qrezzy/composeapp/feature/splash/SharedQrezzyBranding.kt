package software.mazur.qrezzy.composeapp.feature.splash

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_qrezzy_slogan
import software.mazur.qrezzy.composeapp.resources.logo_e
import software.mazur.qrezzy.composeapp.resources.logo_q
import software.mazur.qrezzy.composeapp.resources.logo_r
import software.mazur.qrezzy.composeapp.resources.logo_y
import software.mazur.qrezzy.composeapp.resources.logo_z_1
import software.mazur.qrezzy.composeapp.resources.logo_z_2
import software.mazur.qrezzy.composeapp.resources.qrezzy_slogan
import software.mazur.qrezzy.composeapp.resources.qrezzy_slogan_dark

@Composable
fun SharedQrezzyBranding(isDarkTheme: Boolean, modifier: Modifier = Modifier) {
    var visibleLetterCount by remember {
        mutableIntStateOf(SharedQrezzyBrandingDefaults.Animation.INITIAL_VISIBLE_LETTER_COUNT)
    }
    var isSloganVisible by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        delay(SharedQrezzyBrandingDefaults.Animation.INITIAL_DELAY_MILLIS.milliseconds)

        for (
        visibleCount in SharedQrezzyBrandingDefaults.Animation.FIRST_ANIMATED_LETTER_INDEX..SharedQrezzyBrandingDefaults.logoLetters.size
        ) {
            visibleLetterCount = visibleCount
            delay(SharedQrezzyBrandingDefaults.Animation.LETTER_APPEAR_DELAY_MILLIS.milliseconds)
        }

        delay(SharedQrezzyBrandingDefaults.Animation.SLOGAN_APPEAR_DELAY_MILLIS.milliseconds)
        isSloganVisible = true
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val letterWidth = SharedQrezzyBrandingDefaults.calculateLetterWidth(availableWidth = maxWidth)
        val letterHeight = letterWidth * SharedQrezzyBrandingDefaults.Logo.HEIGHT_RATIO
        val sloganWidth = maxWidth * SharedQrezzyBrandingDefaults.Slogan.WIDTH_FACTOR

        Column(
            modifier = Modifier.width(maxWidth),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SharedQrezzyLogo(
                letters = SharedQrezzyBrandingDefaults.logoLetters,
                visibleLetterCount = visibleLetterCount,
                letterWidth = letterWidth,
                letterHeight = letterHeight
            )

            Spacer(modifier = Modifier.height(SharedQrezzyBrandingDefaults.Slogan.topSpacing))

            SharedQrezzySlogan(
                isDarkTheme = isDarkTheme,
                width = sloganWidth,
                isVisible = isSloganVisible
            )
        }
    }
}

@Composable
private fun SharedQrezzyLogo(letters: List<SharedQrezzyLogoLetterData>, visibleLetterCount: Int, letterWidth: Dp, letterHeight: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        letters.forEach { letter ->
            SharedQrezzyLogoLetter(
                drawableRes = letter.drawableRes,
                width = letterWidth,
                height = letterHeight,
                isVisible = visibleLetterCount >= letter.visibleAtCount
            )
        }
    }
}

@Composable
private fun SharedQrezzyLogoLetter(drawableRes: DrawableResource, width: Dp, height: Dp, isVisible: Boolean) {
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isVisible) {
            SharedQrezzyBrandingDefaults.Animation.VISIBLE_ALPHA
        } else {
            SharedQrezzyBrandingDefaults.Animation.INVISIBLE_ALPHA
        },
        animationSpec = tween(durationMillis = SharedQrezzyBrandingDefaults.Animation.LETTER_FADE_DURATION_MILLIS),
        label = SharedQrezzyBrandingDefaults.Animation.LETTER_ALPHA_LABEL
    )

    Image(
        painter = painterResource(drawableRes),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier
            .width(width)
            .height(height)
            .alpha(animatedAlpha)
    )
}

@Composable
private fun SharedQrezzySlogan(isDarkTheme: Boolean, width: Dp, isVisible: Boolean) {
    val animatedAlpha by animateFloatAsState(
        targetValue = if (isVisible) {
            SharedQrezzyBrandingDefaults.Animation.VISIBLE_ALPHA
        } else {
            SharedQrezzyBrandingDefaults.Animation.INVISIBLE_ALPHA
        },
        animationSpec = tween(durationMillis = SharedQrezzyBrandingDefaults.Animation.SLOGAN_FADE_DURATION_MILLIS),
        label = SharedQrezzyBrandingDefaults.Animation.SLOGAN_ALPHA_LABEL
    )

    Image(
        painter = painterResource(
            if (isDarkTheme) QrezzyRes.drawable.qrezzy_slogan_dark else QrezzyRes.drawable.qrezzy_slogan
        ),
        contentDescription = stringResource(QrezzyRes.string.accessibility_qrezzy_slogan),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .width(width)
            .aspectRatio(SharedQrezzyBrandingDefaults.Slogan.ASPECT_RATIO)
            .alpha(animatedAlpha)
            .padding(start = SharedQrezzyBrandingDefaults.Slogan.startPadding)
    )
}

@Immutable
private data class SharedQrezzyLogoLetterData(val drawableRes: DrawableResource, val visibleAtCount: Int)

private object SharedQrezzyBrandingDefaults {
    val logoLetters = listOf(
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_q, visibleAtCount = 1),
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_r, visibleAtCount = 2),
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_e, visibleAtCount = 3),
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_z_1, visibleAtCount = 4),
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_z_2, visibleAtCount = 5),
        SharedQrezzyLogoLetterData(drawableRes = QrezzyRes.drawable.logo_y, visibleAtCount = 6)
    )

    fun calculateLetterWidth(availableWidth: Dp): Dp = (availableWidth / logoLetters.size)
        .coerceAtMost(Logo.maxLetterWidth)

    object Logo {
        val maxLetterWidth = 60.dp
        const val HEIGHT_RATIO = 1.55f
    }

    object Slogan {
        const val WIDTH_FACTOR = 0.65f
        const val ASPECT_RATIO = 800f / 67f
        val topSpacing = BrutalSpacing.Space12
        val startPadding = BrutalSpacing.Space10
    }

    object Animation {
        const val INITIAL_VISIBLE_LETTER_COUNT = 2
        const val FIRST_ANIMATED_LETTER_INDEX = 3
        const val INITIAL_DELAY_MILLIS = 250
        const val LETTER_APPEAR_DELAY_MILLIS = 180
        const val SLOGAN_APPEAR_DELAY_MILLIS = 100
        const val LETTER_FADE_DURATION_MILLIS = 350
        const val SLOGAN_FADE_DURATION_MILLIS = 600
        const val VISIBLE_ALPHA = 1f
        const val INVISIBLE_ALPHA = 0f
        const val LETTER_ALPHA_LABEL = "qrezzy_logo_letter_alpha"
        const val SLOGAN_ALPHA_LABEL = "qrezzy_slogan_alpha"
    }
}
