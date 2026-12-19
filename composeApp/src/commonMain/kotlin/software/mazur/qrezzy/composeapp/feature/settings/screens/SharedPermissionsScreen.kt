package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_permissions
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.permissions_camera_subtitle
import software.mazur.qrezzy.composeapp.resources.permissions_camera_title
import software.mazur.qrezzy.composeapp.resources.permissions_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.permissions_screen_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_camera

@Composable
fun SharedPermissionsScreen(onOpenAppSettingsClick: () -> Unit, onBackClick: () -> Unit) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.permissions_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_permissions,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.permissions_screen_subtitle)) {
                Column {
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_camera),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.permissions_camera_title),
                        subtitle = stringResource(QrezzyRes.string.permissions_camera_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.mintDark,
                        showDivider = false,
                        onClick = onOpenAppSettingsClick
                    )
                }
            }
        }
    }
}
