package software.mazur.qrezzy.composeapp.feature.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import software.mazur.brutalkit.BrutalAccents
import software.mazur.qrezzy.composeapp.components.SharedHistory
import software.mazur.qrezzy.composeapp.components.SharedQrCode
import software.mazur.qrezzy.composeapp.components.SharedQrCodeScanner
import software.mazur.qrezzy.composeapp.components.SharedSettings
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.navigation_tab_generate
import software.mazur.qrezzy.composeapp.resources.navigation_tab_history
import software.mazur.qrezzy.composeapp.resources.navigation_tab_scan
import software.mazur.qrezzy.composeapp.resources.navigation_tab_settings

enum class SharedHomeTab(val titleRes: StringResource, val icon: ImageVector, val indicatorColor: Color, val selectedIconColor: Color) {
    SCAN(
        titleRes = QrezzyRes.string.navigation_tab_scan,
        icon = SharedQrCodeScanner,
        indicatorColor = BrutalAccents.Default.mint,
        selectedIconColor = BrutalAccents.Default.pinkDark
    ),
    GENERATE(
        titleRes = QrezzyRes.string.navigation_tab_generate,
        icon = SharedQrCode,
        indicatorColor = BrutalAccents.Default.yellow,
        selectedIconColor = BrutalAccents.Default.purpleDark
    ),
    HISTORY(
        titleRes = QrezzyRes.string.navigation_tab_history,
        icon = SharedHistory,
        indicatorColor = BrutalAccents.Default.pink,
        selectedIconColor = BrutalAccents.Default.mintDark
    ),
    SETTINGS(
        titleRes = QrezzyRes.string.navigation_tab_settings,
        icon = SharedSettings,
        indicatorColor = BrutalAccents.Default.purple,
        selectedIconColor = BrutalAccents.Default.yellow
    )
}
