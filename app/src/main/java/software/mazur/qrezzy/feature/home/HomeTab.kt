package software.mazur.qrezzy.feature.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.QrCode
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import software.mazur.brutalkit.BrutalAccents
import software.mazur.qrezzy.R

enum class HomeTab(val titleResId: Int, val icon: ImageVector, val indicatorColor: Color, val selectedIconColor: Color) {
    SCAN(
        titleResId = R.string.navigation_tab_scan,
        icon = Icons.Rounded.QrCodeScanner,
        indicatorColor = BrutalAccents.Default.mint,
        selectedIconColor = BrutalAccents.Default.pinkDark
    ),
    GENERATE(
        titleResId = R.string.navigation_tab_generate,
        icon = Icons.Rounded.QrCode,
        indicatorColor = BrutalAccents.Default.yellow,
        selectedIconColor = BrutalAccents.Default.purpleDark
    ),
    HISTORY(
        titleResId = R.string.navigation_tab_history,
        icon = Icons.Rounded.History,
        indicatorColor = BrutalAccents.Default.pink,
        selectedIconColor = BrutalAccents.Default.mintDark
    ),
    SETTINGS(
        titleResId = R.string.navigation_tab_settings,
        icon = Icons.Rounded.Settings,
        indicatorColor = BrutalAccents.Default.purple,
        selectedIconColor = BrutalAccents.Default.yellow
    )
}
