package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import software.mazur.brutalkit.BrutalTabItem
import software.mazur.brutalkit.BrutalTabs
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab

@Composable
actual fun SharedTopBarButton(
    onClick: () -> Unit,
    iconPainter: Painter,
    label: String,
    modifier: Modifier,
    enabled: Boolean,
    iconTint: Color?
) {
    BrutalTopBarButton(
        onClick = onClick,
        iconPainter = iconPainter,
        label = label,
        modifier = modifier,
        enabled = enabled,
        iconTint = iconTint
    )
}

@Composable
actual fun SharedHistoryFilterTabs(
    tabs: List<BrutalTabItem<SharedHistoryTab>>,
    selectedKey: SharedHistoryTab,
    onSelect: (SharedHistoryTab) -> Unit,
    enabled: Boolean,
    modifier: Modifier
) {
    BrutalTabs(
        tabs = tabs,
        selectedKey = selectedKey,
        onSelect = onSelect,
        enabled = enabled,
        modifier = modifier
    )
}
