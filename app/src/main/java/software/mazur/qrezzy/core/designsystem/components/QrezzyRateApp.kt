package software.mazur.qrezzy.core.designsystem.components

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_share
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.theme.QrezzyMintDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPurpleDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyYellowDark

@Composable
fun QrezzyRateApp(title: String) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.rate_app_share_text)
    val feedbackSubject = stringResource(R.string.rate_app_feedback_subject)
    BrutalListSection(title = title) {
        Column {
            BrutalListItem(
                iconPainter = painterResource(R.drawable.qrezzy_rate),
                title = stringResource(R.string.rate_app_title),
                subtitle = stringResource(R.string.rate_app_subtitle),
                iconBackgroundColor = QrezzyYellowDark,
                iconSize = BrutalIconSize.Size40,
                onClick = { launchPlayStore(context) }
            )
            BrutalListItem(
                iconPainter = brutalPainterResource(BrutalResources.drawable.ic_share),
                title = stringResource(R.string.rate_app_share_title),
                subtitle = stringResource(R.string.rate_app_share_subtitle),
                iconBackgroundColor = QrezzyMintDark,
                iconSize = BrutalIconSize.Size40,
                onClick = { shareApplication(context = context, text = shareText) }
            )
            BrutalListItem(
                iconPainter = painterResource(R.drawable.qrezzy_email),
                title = stringResource(R.string.rate_app_feedback_title),
                subtitle = stringResource(R.string.rate_app_feedback_subtitle),
                iconBackgroundColor = QrezzyPurpleDark,
                iconSize = BrutalIconSize.Size40,
                onClick = { sendFeedbackEmail(context = context, subject = feedbackSubject) },
                showDivider = false
            )
        }
    }
}

private fun launchPlayStore(context: Context) {
    val packageName = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri())
    val browserIntent = Intent(
        Intent.ACTION_VIEW,
        "https://play.google.com/store/apps/details?id=$packageName".toUri()
    )
    runCatching {
        context.startActivity(marketIntent)
    }.onFailure {
        context.startActivity(browserIntent)
    }
}

private fun shareApplication(context: Context, text: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(
            shareIntent,
            context.getString(R.string.rate_app_share_chooser_title)
        )
    )
}

private fun sendFeedbackEmail(context: Context, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:${QrezzyRateAppDefaults.EMAIL_ADDRESS}".toUri()
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    context.startActivity(intent)
}

private object QrezzyRateAppDefaults {
    const val EMAIL_ADDRESS = "slawek.mazur.software@gmail.com"
}
