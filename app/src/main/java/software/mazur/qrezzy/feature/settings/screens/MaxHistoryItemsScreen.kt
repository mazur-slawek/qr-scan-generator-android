package software.mazur.qrezzy.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalRadioButton
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.components.QrezzyHistoryLimitPopup
import software.mazur.qrezzy.domain.settings.model.HistoryLimit
import software.mazur.qrezzy.feature.settings.model.SettingsUiState

@Composable
fun MaxHistoryItemsScreen(
    settingsUiState: SettingsUiState,
    selectedLimit: HistoryLimit,
    onHistoryLimitSelected: (HistoryLimit) -> Unit,
    onBackClick: () -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = MaxHistoryItemsScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.history_limit_screen_title),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles),
            navigation = {
                BrutalTopBarButton(
                    onClick = onBackClick,
                    iconPainter = brutalPainterResource(BrutalResources.drawable.ic_back),
                    label = stringResource(R.string.accessibility_back),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
        )
        QrezzyAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = MaxHistoryItemsScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(MaxHistoryItemsScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_max_items),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = MaxHistoryItemsScreenDefaults.imageTopPadding)
                            .height(MaxHistoryItemsScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.history_limit_screen_subtitle)) {
                        Column(modifier = Modifier.selectableGroup()) {
                            MaxHistoryItemsScreenDefaults.options.forEachIndexed { index, option ->
                                BrutalListItem(
                                    title = stringResource(option.titleResId),
                                    modifier = Modifier.selectable(
                                        selected = selectedLimit == option.limit,
                                        onClick = { onHistoryLimitSelected(option.limit) },
                                        role = Role.RadioButton
                                    ),
                                    trailing = { BrutalRadioButton(selected = selectedLimit == option.limit, onClick = null) },
                                    showDivider = index != MaxHistoryItemsScreenDefaults.options.lastIndex
                                )
                            }
                        }
                    }
                }
                if (settingsUiState.showHistoryLimitReachedPopup) {
                    item { QrezzyHistoryLimitPopup() }
                }
                item { Spacer(modifier = Modifier.height(MaxHistoryItemsScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private object MaxHistoryItemsScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
    val options = listOf(
        HistoryLimitOption(R.string.history_limit_50, HistoryLimit.ITEMS_50),
        HistoryLimitOption(R.string.history_limit_100, HistoryLimit.ITEMS_100),
        HistoryLimitOption(R.string.history_limit_200, HistoryLimit.ITEMS_200),
        HistoryLimitOption(R.string.history_limit_500, HistoryLimit.ITEMS_500),
        HistoryLimitOption(R.string.history_limit_1000, HistoryLimit.ITEMS_1000),
        HistoryLimitOption(R.string.history_limit_unlimited, HistoryLimit.UNLIMITED)
    )
}

private data class HistoryLimitOption(val titleResId: Int, val limit: HistoryLimit)
