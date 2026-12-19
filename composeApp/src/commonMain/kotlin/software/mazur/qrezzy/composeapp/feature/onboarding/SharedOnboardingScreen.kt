package software.mazur.qrezzy.composeapp.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAccents
import software.mazur.brutalkit.BrutalAnimatedBackground
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalCircleButton
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_onboarding_generate_icon
import software.mazur.brutalkit.resources.qrezzy_onboarding_history_icon
import software.mazur.brutalkit.resources.qrezzy_onboarding_scan_icon
import software.mazur.brutalkit.resources.qrezzy_onboarding_share_icon
import software.mazur.brutalkit.resources.qrezzy_onboarding_summary_icon
import software.mazur.qrezzy.composeapp.components.SharedKeyboardArrowRight
import software.mazur.qrezzy.composeapp.feature.onboarding.model.SharedOnboardingItem
import software.mazur.qrezzy.composeapp.feature.onboarding.model.SharedOnboardingItemType
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_next
import software.mazur.qrezzy.composeapp.resources.button_get_started
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.onboarding_generate_description
import software.mazur.qrezzy.composeapp.resources.onboarding_generate_title
import software.mazur.qrezzy.composeapp.resources.onboarding_history_description
import software.mazur.qrezzy.composeapp.resources.onboarding_history_title
import software.mazur.qrezzy.composeapp.resources.onboarding_save_error_description
import software.mazur.qrezzy.composeapp.resources.onboarding_save_error_title
import software.mazur.qrezzy.composeapp.resources.onboarding_scan_description
import software.mazur.qrezzy.composeapp.resources.onboarding_scan_title
import software.mazur.qrezzy.composeapp.resources.onboarding_share_description
import software.mazur.qrezzy.composeapp.resources.onboarding_share_title
import software.mazur.qrezzy.composeapp.resources.onboarding_summary_description
import software.mazur.qrezzy.composeapp.resources.onboarding_summary_title

@Composable
fun SharedOnboardingScreen(uiState: SharedOnboardingUiState, onGetStartedClick: () -> Unit, modifier: Modifier = Modifier) {
    var currentPageIndex by rememberSaveable { mutableIntStateOf(SharedOnboardingDefaults.INITIAL_PAGE_INDEX) }
    val items = SharedOnboardingDefaults.items
    val currentItem = items[currentPageIndex]
    val isLastPage = currentPageIndex == items.lastIndex

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        key(currentItem.accentColor) {
            BrutalAnimatedBackground(
                leftColor = currentItem.accentColor,
                rightColor = currentItem.accentColor
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            AnimatedContent(
                targetState = currentPageIndex,
                transitionSpec = {
                    slideInHorizontally(
                        animationSpec = tween(SharedOnboardingDefaults.Animation.DURATION_MILLIS),
                        initialOffsetX = { fullWidth -> fullWidth }
                    ) +
                        fadeIn(
                            animationSpec = tween(SharedOnboardingDefaults.Animation.DURATION_MILLIS)
                        ) togetherWith slideOutHorizontally(
                            animationSpec = tween(SharedOnboardingDefaults.Animation.DURATION_MILLIS),
                            targetOffsetX = { fullWidth -> -fullWidth }
                        ) +
                        fadeOut(
                            animationSpec = tween(SharedOnboardingDefaults.Animation.DURATION_MILLIS)
                        )
                },
                label = SharedOnboardingDefaults.Animation.CONTENT_TRANSITION_LABEL,
                modifier = Modifier.weight(SharedOnboardingDefaults.Layout.CONTENT_WEIGHT)
            ) { pageIndex ->
                SharedOnboardingContent(item = items[pageIndex], modifier = Modifier.fillMaxSize())
            }

            if (isLastPage && uiState is SharedOnboardingUiState.Error) {
                BrutalNotice(
                    title = stringResource(QrezzyRes.string.onboarding_save_error_title),
                    description = stringResource(QrezzyRes.string.onboarding_save_error_description),
                    modifier = Modifier.padding(horizontal = SharedOnboardingDefaults.BottomSection.horizontalPadding)
                )
            }

            Spacer(modifier = Modifier.height(SharedOnboardingDefaults.BottomSection.topSpacing))

            SharedOnboardingBottomSection(
                items = items,
                currentItem = currentItem,
                isLastPage = isLastPage,
                uiState = uiState,
                onNextClick = {
                    if (currentPageIndex < items.lastIndex) {
                        currentPageIndex += SharedOnboardingDefaults.Navigation.NEXT_PAGE_STEP
                    }
                },
                onGetStartedClick = onGetStartedClick
            )
        }
    }
}

@Composable
private fun SharedOnboardingContent(item: SharedOnboardingItem, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            Image(
                painter = painterResource(item.iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = SharedOnboardingDefaults.Content.maxIllustrationHeight)
            )

            Spacer(modifier = Modifier.height(SharedOnboardingDefaults.Content.imageTitleSpacing))

            Text(
                text = stringResource(item.titleRes),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SharedOnboardingDefaults.Content.titleHorizontalPadding),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(SharedOnboardingDefaults.Content.titleDescriptionSpacing))

            Text(
                text = stringResource(item.descriptionRes),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SharedOnboardingDefaults.Content.descriptionHorizontalPadding),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SharedOnboardingBottomSection(
    items: List<SharedOnboardingItem>,
    currentItem: SharedOnboardingItem,
    isLastPage: Boolean,
    uiState: SharedOnboardingUiState,
    onNextClick: () -> Unit,
    onGetStartedClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(SharedOnboardingDefaults.BottomSection.height)
            .padding(horizontal = SharedOnboardingDefaults.BottomSection.horizontalPadding)
    ) {
        if (isLastPage) {
            val buttonText = if (uiState is SharedOnboardingUiState.Error) {
                stringResource(QrezzyRes.string.common_retry)
            } else {
                stringResource(QrezzyRes.string.button_get_started)
            }
            BrutalButton(
                text = buttonText,
                onClick = onGetStartedClick,
                enabled = uiState !is SharedOnboardingUiState.Saving,
                rightIcon = SharedKeyboardArrowRight,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        } else {
            SharedOnboardingNavigationSection(
                items = items,
                currentItem = currentItem,
                nextIcon = SharedKeyboardArrowRight,
                onNextClick = onNextClick,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
private fun SharedOnboardingNavigationSection(
    items: List<SharedOnboardingItem>,
    currentItem: SharedOnboardingItem,
    nextIcon: ImageVector,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        SharedOnboardingPageIndicators(
            items = items,
            currentItem = currentItem,
            modifier = Modifier
                .height(SharedOnboardingDefaults.Navigation.nextButtonContainerHeight)
                .weight(SharedOnboardingDefaults.Layout.INDICATORS_WEIGHT)
        )
        BrutalCircleButton(
            label = stringResource(QrezzyRes.string.accessibility_next),
            color = currentItem.accentColor,
            icon = nextIcon,
            onClick = onNextClick
        )
    }
}

@Composable
private fun SharedOnboardingPageIndicators(
    items: List<SharedOnboardingItem>,
    currentItem: SharedOnboardingItem,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        items.forEach { item ->
            val isSelected = item == currentItem
            Box(
                modifier = Modifier
                    .padding(horizontal = SharedOnboardingDefaults.Indicator.horizontalPadding)
                    .size(
                        if (isSelected) {
                            SharedOnboardingDefaults.Indicator.selectedSize
                        } else {
                            SharedOnboardingDefaults.Indicator.defaultSize
                        }
                    )
                    .background(
                        color = if (isSelected) currentItem.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = CircleShape
                    )
                    .border(
                        width = SharedOnboardingDefaults.Indicator.borderWidth,
                        color = if (isSelected) MaterialTheme.colorScheme.surfaceDim else MaterialTheme.colorScheme.onSurfaceVariant,
                        shape = CircleShape
                    )
            )
        }
    }
}

private object SharedOnboardingDefaults {
    const val INITIAL_PAGE_INDEX = 0
    val items = listOf(
        SharedOnboardingItem(
            type = SharedOnboardingItemType.SCAN,
            accentColor = BrutalAccents.Default.mint,
            iconRes = BrutalResources.drawable.qrezzy_onboarding_scan_icon,
            titleRes = QrezzyRes.string.onboarding_scan_title,
            descriptionRes = QrezzyRes.string.onboarding_scan_description
        ),
        SharedOnboardingItem(
            type = SharedOnboardingItemType.EDIT,
            accentColor = BrutalAccents.Default.yellow,
            iconRes = BrutalResources.drawable.qrezzy_onboarding_generate_icon,
            titleRes = QrezzyRes.string.onboarding_generate_title,
            descriptionRes = QrezzyRes.string.onboarding_generate_description
        ),
        SharedOnboardingItem(
            type = SharedOnboardingItemType.HISTORY,
            accentColor = BrutalAccents.Default.pink,
            iconRes = BrutalResources.drawable.qrezzy_onboarding_history_icon,
            titleRes = QrezzyRes.string.onboarding_history_title,
            descriptionRes = QrezzyRes.string.onboarding_history_description
        ),
        SharedOnboardingItem(
            type = SharedOnboardingItemType.SHARE,
            accentColor = BrutalAccents.Default.purple,
            iconRes = BrutalResources.drawable.qrezzy_onboarding_share_icon,
            titleRes = QrezzyRes.string.onboarding_share_title,
            descriptionRes = QrezzyRes.string.onboarding_share_description
        ),
        SharedOnboardingItem(
            type = SharedOnboardingItemType.SUMMARY,
            accentColor = BrutalAccents.Default.mint,
            iconRes = BrutalResources.drawable.qrezzy_onboarding_summary_icon,
            titleRes = QrezzyRes.string.onboarding_summary_title,
            descriptionRes = QrezzyRes.string.onboarding_summary_description
        )
    )

    object Layout {
        const val CONTENT_WEIGHT = 1f
        const val INDICATORS_WEIGHT = 1f
    }

    object Navigation {
        const val NEXT_PAGE_STEP = 1
        val nextButtonContainerHeight = 60.dp
    }

    object Content {
        val maxIllustrationHeight = 320.dp
        val titleHorizontalPadding = BrutalSpacing.Space16
        val descriptionHorizontalPadding = 60.dp
        val imageTitleSpacing = BrutalSpacing.Space32
        val titleDescriptionSpacing = BrutalSpacing.Space16
    }

    object BottomSection {
        val topSpacing = BrutalSpacing.Space16
        val horizontalPadding = BrutalSpacing.Space16
        val height = 130.dp
    }

    object Indicator {
        val selectedSize = 20.dp
        val defaultSize = 15.dp
        val horizontalPadding = BrutalSpacing.Space10
        val borderWidth = 2.dp
    }

    object Animation {
        const val DURATION_MILLIS = 450
        const val CONTENT_TRANSITION_LABEL = "onboarding_content_transition"
    }
}
