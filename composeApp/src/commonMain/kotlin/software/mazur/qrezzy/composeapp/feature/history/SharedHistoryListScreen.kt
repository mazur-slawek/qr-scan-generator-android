@file:Suppress("LongParameterList", "TooManyFunctions")

package software.mazur.qrezzy.composeapp.feature.history

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalNotice
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTabItem
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_close
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.qrezzy.composeapp.components.SharedOverlayTopBarContainer
import software.mazur.qrezzy.composeapp.components.SharedStar
import software.mazur.qrezzy.composeapp.feature.history.components.SharedDeleteQrConfirmationDialog
import software.mazur.qrezzy.composeapp.feature.history.components.SharedHistoryListEmpty
import software.mazur.qrezzy.composeapp.feature.history.components.SharedHistoryListFooter
import software.mazur.qrezzy.composeapp.feature.history.components.SharedHistoryListItem
import software.mazur.qrezzy.composeapp.feature.history.components.SharedHistoryListSectionHeader
import software.mazur.qrezzy.composeapp.feature.history.components.SharedHistorySearchBar
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryEmptyAction
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryListUiState
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.feature.home.LocalUseIosGlassChrome
import software.mazur.qrezzy.composeapp.platform.SharedHistoryFilterTabs
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_delete_selected
import software.mazur.qrezzy.composeapp.resources.accessibility_exit_selection
import software.mazur.qrezzy.composeapp.resources.accessibility_loading_history
import software.mazur.qrezzy.composeapp.resources.common_retry
import software.mazur.qrezzy.composeapp.resources.history_error_description
import software.mazur.qrezzy.composeapp.resources.history_error_title
import software.mazur.qrezzy.composeapp.resources.history_section_favorites
import software.mazur.qrezzy.composeapp.resources.history_select
import software.mazur.qrezzy.composeapp.resources.history_tab_all
import software.mazur.qrezzy.composeapp.resources.history_tab_generated
import software.mazur.qrezzy.composeapp.resources.history_tab_scanned
import software.mazur.qrezzy.composeapp.resources.navigation_subtitle_history
import software.mazur.qrezzy.composeapp.resources.navigation_title_history
import software.mazur.qrezzy.composeapp.resources.qrezzy_selection
import software.mazur.qrezzy.composeapp.resources.qrezzy_selection_dark
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.domain.qr.model.Qr

@Composable
fun SharedHistoryListScreen(
    uiState: SharedHistoryListUiState,
    isDarkTheme: Boolean,
    onHistoryItemClick: (Long) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearchQuery: () -> Unit,
    onTabSelected: (SharedHistoryTab) -> Unit,
    onEnterDeleteMode: () -> Unit,
    onExitDeleteMode: () -> Unit,
    onToggleItemSelection: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    onDeleteConfirmationDismiss: () -> Unit,
    onDeleteConfirmationConfirm: () -> Unit,
    onFavoriteClick: (Qr) -> Unit,
    onRetryClick: () -> Unit,
    onEmptyActionClick: ((SharedHistoryEmptyAction) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    if (uiState.isDeleteConfirmationVisible) {
        SharedDeleteQrConfirmationDialog(
            count = uiState.selectedItemIds.size,
            onCancelClick = onDeleteConfirmationDismiss,
            onConfirmClick = onDeleteConfirmationConfirm
        )
    }

    SharedOverlayTopBarContainer(
        horizontalPadding = SharedHistoryScreenDefaults.screenPadding,
        modifier = modifier,
        defaultHeaderHeight = SharedHistoryScreenDefaults.defaultOverlayHeaderHeight,
        topBar = {
            Column {
                SharedHistoryTopBar(
                    isDarkTheme = isDarkTheme,
                    isDeleteModeEnabled = uiState.isDeleteModeEnabled,
                    canDeleteSelected = uiState.canDeleteSelected,
                    hasItems = uiState.hasItems,
                    onEnterDeleteMode = onEnterDeleteMode,
                    onExitDeleteMode = onExitDeleteMode,
                    onDeleteSelected = onDeleteSelected
                )
                Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.topBarSearchSpacing))
                SharedHistorySearchBar(
                    query = uiState.searchQuery,
                    enabled = !uiState.isDeleteModeEnabled,
                    onQueryChange = onSearchQueryChange,
                    onClearClick = onClearSearchQuery
                )
                Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.searchBarTabBarSpacing))
                SharedHistoryFilterTabs(
                    tabs = sharedHistoryTabItems(),
                    selectedKey = uiState.selectedTab,
                    onSelect = onTabSelected,
                    enabled = !uiState.isDeleteModeEnabled
                )
            }
        }
    ) { topContentPadding ->
        SharedHistoryContent(
            uiState = uiState,
            topContentPadding = topContentPadding,
            onHistoryItemClick = onHistoryItemClick,
            onEmptyActionClick = onEmptyActionClick,
            onToggleItemSelection = onToggleItemSelection,
            onFavoriteClick = onFavoriteClick,
            onRetryClick = onRetryClick,
            onClearFocus = focusManager::clearFocus
        )
    }
}

@Composable
private fun sharedHistoryTabItems(): List<BrutalTabItem<SharedHistoryTab>> = listOf(
    BrutalTabItem(key = SharedHistoryTab.ALL, label = stringResource(QrezzyRes.string.history_tab_all)),
    BrutalTabItem(key = SharedHistoryTab.SCANNED, label = stringResource(QrezzyRes.string.history_tab_scanned)),
    BrutalTabItem(key = SharedHistoryTab.GENERATED, label = stringResource(QrezzyRes.string.history_tab_generated))
)

@Composable
private fun SharedHistoryTopBar(
    isDarkTheme: Boolean,
    isDeleteModeEnabled: Boolean,
    canDeleteSelected: Boolean,
    hasItems: Boolean,
    onEnterDeleteMode: () -> Unit,
    onExitDeleteMode: () -> Unit,
    onDeleteSelected: () -> Unit
) {
    BrutalTopBar(
        title = stringResource(QrezzyRes.string.navigation_title_history),
        subtitle = stringResource(QrezzyRes.string.navigation_subtitle_history),
        titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
    ) {
        AnimatedContent(
            targetState = isDeleteModeEnabled,
            transitionSpec = {
                (
                    fadeIn(
                        animationSpec = tween(SharedHistoryScreenDefaults.TopBarAnimation.FADE_IN_DURATION_MILLIS)
                    ) + scaleIn(
                        initialScale = SharedHistoryScreenDefaults.TopBarAnimation.INITIAL_SCALE,
                        animationSpec = tween(SharedHistoryScreenDefaults.TopBarAnimation.SCALE_IN_DURATION_MILLIS)
                    )
                    ).togetherWith(
                    fadeOut(
                        animationSpec = tween(SharedHistoryScreenDefaults.TopBarAnimation.FADE_OUT_DURATION_MILLIS)
                    ) + scaleOut(
                        targetScale = SharedHistoryScreenDefaults.TopBarAnimation.TARGET_SCALE,
                        animationSpec = tween(SharedHistoryScreenDefaults.TopBarAnimation.SCALE_OUT_DURATION_MILLIS)
                    )
                ).using(SizeTransform(clip = false))
            },
            label = "shared_history_top_bar_actions_animation"
        ) { isDeleteMode ->
            if (isDeleteMode) {
                SharedHistoryDeleteModeActions(
                    canDeleteSelected = canDeleteSelected,
                    onExitDeleteMode = onExitDeleteMode,
                    onDeleteSelected = onDeleteSelected
                )
            } else {
                SharedTopBarButton(
                    label = stringResource(QrezzyRes.string.history_select),
                    enabled = hasItems,
                    onClick = onEnterDeleteMode,
                    iconPainter = painterResource(
                        if (isDarkTheme) QrezzyRes.drawable.qrezzy_selection_dark else QrezzyRes.drawable.qrezzy_selection
                    )
                )
            }
        }
    }
}

@Composable
private fun SharedHistoryDeleteModeActions(canDeleteSelected: Boolean, onExitDeleteMode: () -> Unit, onDeleteSelected: () -> Unit) {
    Row {
        SharedTopBarButton(
            label = stringResource(QrezzyRes.string.accessibility_exit_selection),
            onClick = onExitDeleteMode,
            iconPainter = painterResource(BrutalResources.drawable.ic_close),
            iconTint = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(SharedHistoryScreenDefaults.topBarActionSpacing))
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(
                animationSpec = tween(SharedHistoryScreenDefaults.TopBarAnimation.DELETE_BUTTON_DELAY_MILLIS)
            ) + scaleIn(initialScale = SharedHistoryScreenDefaults.TopBarAnimation.INITIAL_SCALE)
        ) {
            SharedTopBarButton(
                label = stringResource(QrezzyRes.string.accessibility_delete_selected),
                onClick = onDeleteSelected,
                enabled = canDeleteSelected,
                iconPainter = painterResource(BrutalResources.drawable.ic_delete)
            )
        }
    }
}

@Composable
private fun SharedHistoryContent(
    uiState: SharedHistoryListUiState,
    topContentPadding: Dp,
    onHistoryItemClick: (Long) -> Unit,
    onEmptyActionClick: ((SharedHistoryEmptyAction) -> Unit)?,
    onToggleItemSelection: (Long) -> Unit,
    onFavoriteClick: (Qr) -> Unit,
    onRetryClick: () -> Unit,
    onClearFocus: () -> Unit
) {
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = { onClearFocus() }) },
        contentAlignment = Alignment.Center
    ) {
        when {
            uiState.isInitialLoading -> Box(
                modifier = Modifier.padding(top = topContentPadding, bottom = bottomOverlayPadding)
            ) {
                SharedHistoryLoadingState()
            }
            uiState.hasReadError -> Box(
                modifier = Modifier.padding(top = topContentPadding, bottom = bottomOverlayPadding)
            ) {
                SharedHistoryErrorState(onRetryClick = onRetryClick)
            }
            !uiState.hasItems -> Box(
                modifier = Modifier.padding(top = topContentPadding, bottom = bottomOverlayPadding)
            ) {
                SharedHistoryListEmpty(
                    selectedTab = uiState.selectedTab,
                    onEmptyActionClick = onEmptyActionClick
                )
            }
            else -> SharedHistoryLazyList(
                uiState = uiState,
                topContentPadding = topContentPadding,
                onHistoryItemClick = onHistoryItemClick,
                onToggleItemSelection = onToggleItemSelection,
                onFavoriteClick = onFavoriteClick
            )
        }
    }
}

@Composable
private fun SharedHistoryLoadingState() {
    val loadingDescription = stringResource(QrezzyRes.string.accessibility_loading_history)
    CircularProgressIndicator(
        modifier = Modifier.semantics { contentDescription = loadingDescription }
    )
}

@Composable
private fun SharedHistoryErrorState(onRetryClick: () -> Unit) {
    Column {
        BrutalNotice(
            title = stringResource(QrezzyRes.string.history_error_title),
            description = stringResource(QrezzyRes.string.history_error_description)
        )
        Spacer(modifier = Modifier.height(BrutalSpacing.Space16))
        BrutalButton(
            text = stringResource(QrezzyRes.string.common_retry),
            onClick = onRetryClick,
            elevation = 0.dp
        )
    }
}

@Composable
private fun SharedHistoryLazyList(
    uiState: SharedHistoryListUiState,
    topContentPadding: Dp,
    onHistoryItemClick: (Long) -> Unit,
    onToggleItemSelection: (Long) -> Unit,
    onFavoriteClick: (Qr) -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.surfaceContainer
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    val useGlassChrome = LocalUseIosGlassChrome.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topContentPadding,
            bottom = SharedHistoryScreenDefaults.screenPadding + bottomOverlayPadding
        )
    ) {
        if (uiState.favoriteItems.isNotEmpty()) {
            favoritesSectionItems(
                items = uiState.favoriteItems,
                borderColor = borderColor,
                isDeleteModeEnabled = uiState.isDeleteModeEnabled,
                selectedItemIds = uiState.selectedItemIds,
                onRowClick = { qrId ->
                    if (uiState.isDeleteModeEnabled) onToggleItemSelection(qrId) else onHistoryItemClick(qrId)
                },
                onFavoriteClick = onFavoriteClick
            )
        }

        uiState.sections.forEach { section ->
            if (useGlassChrome) {
                item(key = "history_header_${section.date}") {
                    SharedHistoryListSectionHeader(
                        text = section.date,
                        backgroundColor = Color.Transparent
                    )
                }
            } else {
                stickyHeader(key = "history_header_${section.date}") {
                    SharedHistoryListSectionHeader(text = section.date)
                }
            }
            sectionRowItems(
                sectionKeyPrefix = "section_${section.date}",
                items = section.items,
                borderColor = borderColor,
                hasSectionHeaderAbove = false,
                isDeleteModeEnabled = uiState.isDeleteModeEnabled,
                selectedItemIds = uiState.selectedItemIds,
                onRowClick = { qrId ->
                    if (uiState.isDeleteModeEnabled) onToggleItemSelection(qrId) else onHistoryItemClick(qrId)
                },
                onFavoriteClick = onFavoriteClick
            )
        }

        if (uiState.searchQuery.isBlank()) {
            item(key = SharedHistoryScreenDefaults.Footer.KEY) {
                Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.footerVerticalSpacing))
                SharedHistoryListFooter()
                Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.footerVerticalSpacing))
            }
        }
    }
}

private fun LazyListScope.favoritesSectionItems(
    items: List<Qr>,
    borderColor: Color,
    isDeleteModeEnabled: Boolean,
    selectedItemIds: Set<Long>,
    onRowClick: (Long) -> Unit,
    onFavoriteClick: (Qr) -> Unit
) {
    item(key = SharedHistoryScreenDefaults.Favorites.HEADER_KEY) {
        Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.sectionSpacing * 2))
        SectionRowFrame(
            isFirst = true,
            isLast = false,
            borderColor = borderColor,
            modifier = Modifier.animateItem()
        ) {
            FavoritesSectionHeader()
        }
    }
    sectionRowItems(
        sectionKeyPrefix = SharedHistoryScreenDefaults.Favorites.ROW_KEY_PREFIX,
        items = items,
        borderColor = borderColor,
        hasSectionHeaderAbove = true,
        isDeleteModeEnabled = isDeleteModeEnabled,
        selectedItemIds = selectedItemIds,
        onRowClick = onRowClick,
        onFavoriteClick = onFavoriteClick
    )
}

private fun LazyListScope.sectionRowItems(
    sectionKeyPrefix: String,
    items: List<Qr>,
    borderColor: Color,
    hasSectionHeaderAbove: Boolean,
    isDeleteModeEnabled: Boolean,
    selectedItemIds: Set<Long>,
    onRowClick: (Long) -> Unit,
    onFavoriteClick: (Qr) -> Unit
) {
    itemsIndexed(
        items = items,
        key = { _, qr -> "${sectionKeyPrefix}_${qr.id}" }
    ) { index, qr ->
        val isFirst = !hasSectionHeaderAbove && index == 0
        val isLast = index == items.lastIndex
        Column(modifier = Modifier.animateItem()) {
            SectionRowFrame(
                isFirst = isFirst,
                isLast = isLast,
                borderColor = borderColor
            ) {
                SharedHistoryListItem(
                    qr = qr,
                    isDeleteModeEnabled = isDeleteModeEnabled,
                    isSelected = qr.id in selectedItemIds,
                    onClick = { onRowClick(qr.id) },
                    onFavoriteClick = { onFavoriteClick(qr) }
                )
            }
            if (isLast) {
                Spacer(modifier = Modifier.height(SharedHistoryScreenDefaults.sectionSpacing))
            }
        }
    }
}

@Composable
private fun SectionRowFrame(
    isFirst: Boolean,
    isLast: Boolean,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val radius = SharedHistoryScreenDefaults.Section.cornerRadius
    val borderWidth = SharedHistoryScreenDefaults.Section.borderWidth
    val shape = RoundedCornerShape(
        topStart = if (isFirst) radius else 0.dp,
        topEnd = if (isFirst) radius else 0.dp,
        bottomStart = if (isLast) radius else 0.dp,
        bottomEnd = if (isLast) radius else 0.dp
    )
    val frameBorderModifier = if (isFirst && isLast) {
        Modifier.border(width = borderWidth, color = borderColor, shape = shape)
    } else {
        Modifier.drawWithContent {
            drawContent()
            drawSectionRowBorder(
                borderColor = borderColor,
                strokeWidth = borderWidth.toPx(),
                cornerRadius = radius.toPx(),
                isFirst = isFirst,
                isLast = isLast
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(frameBorderModifier)
    ) {
        content()
        if (!isLast) {
            HorizontalDivider(
                color = borderColor,
                thickness = SharedHistoryScreenDefaults.Section.dividerThickness
            )
        }
    }
}

private fun ContentDrawScope.drawSectionRowBorder(
    borderColor: Color,
    strokeWidth: Float,
    cornerRadius: Float,
    isFirst: Boolean,
    isLast: Boolean
) {
    val half = strokeWidth / 2f
    val left = half
    val right = size.width - half
    val top = half
    val bottom = size.height - half
    val arcRadius = (cornerRadius - half).coerceAtLeast(0f)
    val arcDiameter = arcRadius * 2f

    val path = Path().apply {
        if (isFirst) {
            moveTo(left, size.height)
            lineTo(left, top + arcRadius)
            arcTo(
                Rect(left, top, left + arcDiameter, top + arcDiameter),
                SharedHistoryScreenDefaults.Section.ANGLE_LEFT,
                SharedHistoryScreenDefaults.Section.SWEEP_CLOCKWISE,
                false
            )
            lineTo(right - arcRadius, top)
            arcTo(
                Rect(right - arcDiameter, top, right, top + arcDiameter),
                SharedHistoryScreenDefaults.Section.ANGLE_TOP,
                SharedHistoryScreenDefaults.Section.SWEEP_CLOCKWISE,
                false
            )
            lineTo(right, size.height)
        } else if (isLast) {
            moveTo(left, 0f)
            lineTo(left, bottom - arcRadius)
            arcTo(
                Rect(left, bottom - arcDiameter, left + arcDiameter, bottom),
                SharedHistoryScreenDefaults.Section.ANGLE_LEFT,
                SharedHistoryScreenDefaults.Section.SWEEP_COUNTER_CLOCKWISE,
                false
            )
            lineTo(right - arcRadius, bottom)
            arcTo(
                Rect(right - arcDiameter, bottom - arcDiameter, right, bottom),
                SharedHistoryScreenDefaults.Section.ANGLE_BOTTOM,
                SharedHistoryScreenDefaults.Section.SWEEP_COUNTER_CLOCKWISE,
                false
            )
            lineTo(right, 0f)
        } else {
            moveTo(left, 0f)
            lineTo(left, size.height)
            moveTo(right, 0f)
            lineTo(right, size.height)
        }
    }
    drawPath(path = path, color = borderColor, style = Stroke(width = strokeWidth))
}

@Composable
private fun FavoritesSectionHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = MaterialTheme.colorScheme.surface)
            .padding(
                horizontal = SharedHistoryScreenDefaults.FavoritesHeader.horizontalPadding,
                vertical = SharedHistoryScreenDefaults.FavoritesHeader.verticalPadding
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SharedHistoryScreenDefaults.FavoritesHeader.iconTextSpacing)
    ) {
        Icon(
            imageVector = SharedStar,
            contentDescription = null,
            modifier = Modifier.size(BrutalIconSize.Size24),
            tint = BrutalTheme.accents.yellowDark
        )
        Text(
            text = stringResource(QrezzyRes.string.history_section_favorites).uppercase(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private object SharedHistoryScreenDefaults {
    val screenPadding = BrutalSpacing.Space16
    val topBarSearchSpacing = BrutalSpacing.Space16
    val searchBarTabBarSpacing = BrutalSpacing.Space12
    val topBarActionSpacing = BrutalSpacing.Space8
    val sectionSpacing = 7.dp
    val footerVerticalSpacing = BrutalSpacing.Space14
    val defaultOverlayHeaderHeight = 176.dp

    object Favorites {
        const val HEADER_KEY = "favorites_header"
        const val ROW_KEY_PREFIX = "fav"
    }

    object Footer {
        const val KEY = "history_footer"
    }

    object FavoritesHeader {
        val horizontalPadding = BrutalSpacing.Space12
        val verticalPadding = BrutalSpacing.Space8
        val iconTextSpacing = 5.dp
    }

    object Section {
        val cornerRadius = 12.dp
        val borderWidth = 1.dp
        val dividerThickness = 1.dp
        const val ANGLE_BOTTOM = 90f
        const val ANGLE_LEFT = 180f
        const val ANGLE_TOP = 270f
        const val SWEEP_CLOCKWISE = 90f
        const val SWEEP_COUNTER_CLOCKWISE = -90f
    }

    object TopBarAnimation {
        const val FADE_IN_DURATION_MILLIS = 180
        const val FADE_OUT_DURATION_MILLIS = 120
        const val SCALE_IN_DURATION_MILLIS = 220
        const val SCALE_OUT_DURATION_MILLIS = 120
        const val DELETE_BUTTON_DELAY_MILLIS = 120
        const val INITIAL_SCALE = 0.92f
        const val TARGET_SCALE = 0.96f
    }
}
