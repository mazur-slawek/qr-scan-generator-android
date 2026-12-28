package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalRadioButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_max_items
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedHistoryLimitPopup
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.history_limit_100
import software.mazur.qrezzy.composeapp.resources.history_limit_1000
import software.mazur.qrezzy.composeapp.resources.history_limit_200
import software.mazur.qrezzy.composeapp.resources.history_limit_50
import software.mazur.qrezzy.composeapp.resources.history_limit_500
import software.mazur.qrezzy.composeapp.resources.history_limit_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.history_limit_screen_title
import software.mazur.qrezzy.composeapp.resources.history_limit_unlimited
import software.mazur.qrezzy.domain.settings.model.HistoryLimit

@Composable
fun SharedMaxHistoryItemsScreen(
    selectedLimit: HistoryLimit,
    showHistoryLimitReachedPopup: Boolean,
    onHistoryLimitSelected: (HistoryLimit) -> Unit,
    onBackClick: () -> Unit
) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.history_limit_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_max_items,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.history_limit_screen_subtitle)) {
                Column(modifier = Modifier.selectableGroup()) {
                    HistoryLimitOptions.forEachIndexed { index, option ->
                        val isSelected = selectedLimit == option.limit
                        BrutalListItem(
                            title = stringResource(option.title),
                            modifier = Modifier.selectable(
                                selected = isSelected,
                                onClick = { onHistoryLimitSelected(option.limit) },
                                role = Role.RadioButton
                            ),
                            trailing = { BrutalRadioButton(selected = isSelected, onClick = null) },
                            showDivider = index != HistoryLimitOptions.lastIndex
                        )
                    }
                }
            }
        }
        if (showHistoryLimitReachedPopup) {
            item { SharedHistoryLimitPopup() }
        }
    }
}

private data class HistoryLimitOption(val title: StringResource, val limit: HistoryLimit)

private val HistoryLimitOptions = listOf(
    HistoryLimitOption(QrezzyRes.string.history_limit_50, HistoryLimit.ITEMS_50),
    HistoryLimitOption(QrezzyRes.string.history_limit_100, HistoryLimit.ITEMS_100),
    HistoryLimitOption(QrezzyRes.string.history_limit_200, HistoryLimit.ITEMS_200),
    HistoryLimitOption(QrezzyRes.string.history_limit_500, HistoryLimit.ITEMS_500),
    HistoryLimitOption(QrezzyRes.string.history_limit_1000, HistoryLimit.ITEMS_1000),
    HistoryLimitOption(QrezzyRes.string.history_limit_unlimited, HistoryLimit.UNLIMITED)
)
