package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_rate_app
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedRateAppSection
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.rate_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.rate_screen_title

@Composable
fun SharedRateAppScreen(
    onRateAppClick: () -> Unit,
    onShareAppClick: (text: String, chooserTitle: String) -> Unit,
    onSendFeedbackEmailClick: (address: String, subject: String) -> Unit,
    onBackClick: () -> Unit
) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.rate_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_rate_app,
        onBackClick = onBackClick
    ) {
        item {
            SharedRateAppSection(
                title = stringResource(QrezzyRes.string.rate_screen_subtitle),
                onRateAppClick = onRateAppClick,
                onShareAppClick = onShareAppClick,
                onSendFeedbackEmailClick = onSendFeedbackEmailClick
            )
        }
    }
}
