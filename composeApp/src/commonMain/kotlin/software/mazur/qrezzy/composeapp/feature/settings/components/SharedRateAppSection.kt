package software.mazur.qrezzy.composeapp.feature.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_share
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qrezzy_email
import software.mazur.qrezzy.composeapp.resources.qrezzy_rate
import software.mazur.qrezzy.composeapp.resources.rate_app_feedback_subject
import software.mazur.qrezzy.composeapp.resources.rate_app_feedback_subtitle
import software.mazur.qrezzy.composeapp.resources.rate_app_feedback_title
import software.mazur.qrezzy.composeapp.resources.rate_app_share_chooser_title
import software.mazur.qrezzy.composeapp.resources.rate_app_share_subtitle
import software.mazur.qrezzy.composeapp.resources.rate_app_share_text
import software.mazur.qrezzy.composeapp.resources.rate_app_share_title
import software.mazur.qrezzy.composeapp.resources.rate_app_subtitle
import software.mazur.qrezzy.composeapp.resources.rate_app_title

internal const val QREZZY_SUPPORT_EMAIL = "slawek.mazur.software@gmail.com"

@Composable
fun SharedRateAppSection(
    title: String,
    onRateAppClick: () -> Unit,
    onShareAppClick: (text: String, chooserTitle: String) -> Unit,
    onSendFeedbackEmailClick: (address: String, subject: String) -> Unit
) {
    val shareText = stringResource(QrezzyRes.string.rate_app_share_text)
    val shareChooserTitle = stringResource(QrezzyRes.string.rate_app_share_chooser_title)
    val feedbackSubject = stringResource(QrezzyRes.string.rate_app_feedback_subject)

    BrutalListSection(title = title) {
        Column {
            BrutalListItem(
                iconPainter = painterResource(QrezzyRes.drawable.qrezzy_rate),
                title = stringResource(QrezzyRes.string.rate_app_title),
                subtitle = stringResource(QrezzyRes.string.rate_app_subtitle),
                iconBackgroundColor = BrutalTheme.accents.yellowDark,
                iconSize = BrutalIconSize.Size40,
                onClick = onRateAppClick
            )
            BrutalListItem(
                iconPainter = painterResource(BrutalResources.drawable.ic_share),
                title = stringResource(QrezzyRes.string.rate_app_share_title),
                subtitle = stringResource(QrezzyRes.string.rate_app_share_subtitle),
                iconBackgroundColor = BrutalTheme.accents.mintDark,
                iconSize = BrutalIconSize.Size40,
                onClick = { onShareAppClick(shareText, shareChooserTitle) }
            )
            BrutalListItem(
                iconPainter = painterResource(QrezzyRes.drawable.qrezzy_email),
                title = stringResource(QrezzyRes.string.rate_app_feedback_title),
                subtitle = stringResource(QrezzyRes.string.rate_app_feedback_subtitle),
                iconBackgroundColor = BrutalTheme.accents.purpleDark,
                iconSize = BrutalIconSize.Size40,
                onClick = { onSendFeedbackEmailClick(QREZZY_SUPPORT_EMAIL, feedbackSubject) },
                showDivider = false
            )
        }
    }
}
