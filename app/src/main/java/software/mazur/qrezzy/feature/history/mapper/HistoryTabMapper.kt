package software.mazur.qrezzy.feature.history.mapper

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import software.mazur.brutalkit.BrutalTabItem
import software.mazur.qrezzy.R
import software.mazur.qrezzy.feature.history.model.HistoryTab

@Composable
fun historyTabItems(): List<BrutalTabItem<HistoryTab>> = HistoryTab.entries.map { tab ->
    BrutalTabItem(key = tab, label = stringResource(tab.titleResId))
}

private val HistoryTab.titleResId: Int
    get() =
        when (this) {
            HistoryTab.ALL -> R.string.history_tab_all
            HistoryTab.SCANNED -> R.string.history_tab_scanned
            HistoryTab.GENERATED -> R.string.history_tab_generated
        }
