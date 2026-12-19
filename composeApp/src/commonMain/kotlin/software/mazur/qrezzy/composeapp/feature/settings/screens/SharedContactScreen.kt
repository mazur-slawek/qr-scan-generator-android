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
import software.mazur.brutalkit.resources.qrezzy_mascot_contact
import software.mazur.qrezzy.composeapp.feature.settings.components.QREZZY_SUPPORT_EMAIL
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.contact_email_subject
import software.mazur.qrezzy.composeapp.resources.contact_email_subtitle
import software.mazur.qrezzy.composeapp.resources.contact_email_title
import software.mazur.qrezzy.composeapp.resources.contact_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.contact_screen_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_email

@Composable
fun SharedContactScreen(onSendEmailClick: (address: String, subject: String) -> Unit, onBackClick: () -> Unit) {
    val emailSubject = stringResource(QrezzyRes.string.contact_email_subject)
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.contact_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_contact,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.contact_screen_subtitle)) {
                Column {
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_email),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.contact_email_title),
                        subtitle = stringResource(QrezzyRes.string.contact_email_subtitle),
                        iconBackgroundColor = BrutalTheme.accents.purpleDark,
                        showDivider = false,
                        onClick = { onSendEmailClick(QREZZY_SUPPORT_EMAIL, emailSubject) }
                    )
                }
            }
        }
    }
}
