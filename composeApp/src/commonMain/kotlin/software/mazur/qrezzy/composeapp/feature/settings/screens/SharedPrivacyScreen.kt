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
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.brutalkit.resources.ic_share
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.privacy_data_collect_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_data_collect_title
import software.mazur.qrezzy.composeapp.resources.privacy_data_deletion_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_data_deletion_title
import software.mazur.qrezzy.composeapp.resources.privacy_data_security_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_data_security_title
import software.mazur.qrezzy.composeapp.resources.privacy_data_sharing_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_data_sharing_title
import software.mazur.qrezzy.composeapp.resources.privacy_data_usage_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_data_usage_title
import software.mazur.qrezzy.composeapp.resources.privacy_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.privacy_screen_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_list
import software.mazur.qrezzy.composeapp.resources.qrezzy_lock
import software.mazur.qrezzy.composeapp.resources.qrezzy_mascot_privacy
import software.mazur.qrezzy.composeapp.resources.qrezzy_privacy

@Composable
fun SharedPrivacyScreen(onBackClick: () -> Unit) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.privacy_screen_title),
        mascot = QrezzyRes.drawable.qrezzy_mascot_privacy,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.privacy_screen_subtitle)) {
                Column {
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_privacy),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.privacy_data_collect_title),
                        subtitle = stringResource(QrezzyRes.string.privacy_data_collect_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.mintDark
                    )
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_list),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.privacy_data_usage_title),
                        subtitle = stringResource(QrezzyRes.string.privacy_data_usage_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.purpleDark
                    )
                    BrutalListItem(
                        iconPainter = painterResource(BrutalResources.drawable.ic_share),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.privacy_data_sharing_title),
                        subtitle = stringResource(QrezzyRes.string.privacy_data_sharing_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.mintDark
                    )
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_lock),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.privacy_data_security_title),
                        subtitle = stringResource(QrezzyRes.string.privacy_data_security_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.yellowDark
                    )
                    BrutalListItem(
                        iconPainter = painterResource(BrutalResources.drawable.ic_delete),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.privacy_data_deletion_title),
                        subtitle = stringResource(QrezzyRes.string.privacy_data_deletion_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.pinkDark,
                        showDivider = false
                    )
                }
            }
        }
    }
}
