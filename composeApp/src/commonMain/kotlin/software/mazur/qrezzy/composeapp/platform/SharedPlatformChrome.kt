package software.mazur.qrezzy.composeapp.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import software.mazur.brutalkit.BrutalTabItem
import software.mazur.qrezzy.composeapp.feature.history.model.SharedHistoryTab

@Composable
expect fun SharedTopBarButton(
    onClick: () -> Unit,
    iconPainter: Painter,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    iconTint: Color? = null
)

@Composable
expect fun SharedHistoryFilterTabs(
    tabs: List<BrutalTabItem<SharedHistoryTab>>,
    selectedKey: SharedHistoryTab,
    onSelect: (SharedHistoryTab) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
)
