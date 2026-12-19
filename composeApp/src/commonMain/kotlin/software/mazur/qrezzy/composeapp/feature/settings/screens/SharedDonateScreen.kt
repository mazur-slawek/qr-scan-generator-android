package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_donate
import software.mazur.qrezzy.composeapp.feature.settings.components.SharedRateAppSection
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.donate_buy_coffee_subtitle
import software.mazur.qrezzy.composeapp.resources.donate_buy_coffee_title
import software.mazur.qrezzy.composeapp.resources.donate_other_support_title
import software.mazur.qrezzy.composeapp.resources.donate_screen_title
import software.mazur.qrezzy.composeapp.resources.donate_support_section_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_coffee

private const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/slawek_mazur"

@Composable
fun SharedDonateScreen(
    onOpenExternalUrlClick: (String) -> Unit,
    onRateAppClick: () -> Unit,
    onShareAppClick: (text: String, chooserTitle: String) -> Unit,
    onSendFeedbackEmailClick: (address: String, subject: String) -> Unit,
    onBackClick: () -> Unit
) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.donate_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_donate,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.donate_support_section_title)) {
                Column {
                    BrutalListItem(
                        iconPainter = painterResource(QrezzyRes.drawable.qrezzy_coffee),
                        title = stringResource(QrezzyRes.string.donate_buy_coffee_title),
                        subtitle = stringResource(QrezzyRes.string.donate_buy_coffee_subtitle),
                        iconSize = BrutalIconSize.Size40,
                        showDivider = false,
                        onClick = { onOpenExternalUrlClick(BUY_ME_A_COFFEE_URL) }
                    )
                }
            }
        }
        item {
            SharedRateAppSection(
                title = stringResource(QrezzyRes.string.donate_other_support_title),
                onRateAppClick = onRateAppClick,
                onShareAppClick = onShareAppClick,
                onSendFeedbackEmailClick = onSendFeedbackEmailClick
            )
        }
    }
}
