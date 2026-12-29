package software.mazur.qrezzy.composeapp.feature.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.app_copyright
import software.mazur.qrezzy.composeapp.resources.qrezzy_heart_purple
import software.mazur.qrezzy.composeapp.resources.qrezzy_heart_red
import software.mazur.qrezzy.composeapp.resources.settings_footer_author
import software.mazur.qrezzy.composeapp.resources.settings_footer_made_with
import software.mazur.qrezzy.composeapp.resources.settings_footer_thanks

@Composable
fun SharedSettingsListFooterCard(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = SettingsListFooterDefaults.Border.width,
                    color = BrutalTheme.accents.mintDark.copy(alpha = SettingsListFooterDefaults.Border.ALPHA),
                    shape = ShapeDefaults.Medium
                )
                .background(
                    color = BrutalTheme.accents.mint.copy(alpha = SettingsListFooterDefaults.BACKGROUND_ALPHA),
                    shape = ShapeDefaults.Medium
                )
                .padding(SettingsListFooterDefaults.contentPadding),
            horizontalArrangement = Arrangement.spacedBy(SettingsListFooterDefaults.contentSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FooterText(
                        text = stringResource(QrezzyRes.string.settings_footer_thanks),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(Modifier.size(SettingsListFooterDefaults.smallSpacing))
                    Icon(
                        painter = painterResource(QrezzyRes.drawable.qrezzy_heart_purple),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(BrutalIconSize.Size20)
                    )
                }
                Spacer(Modifier.height(SettingsListFooterDefaults.textSpacing))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FooterText(
                        text = stringResource(QrezzyRes.string.settings_footer_made_with),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.size(SettingsListFooterDefaults.tinySpacing))
                    Icon(
                        painter = painterResource(QrezzyRes.drawable.qrezzy_heart_red),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(BrutalIconSize.Size16)
                    )
                    Spacer(Modifier.size(SettingsListFooterDefaults.tinySpacing))
                    FooterText(
                        text = stringResource(QrezzyRes.string.settings_footer_author),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
fun SharedCopyright(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier,
        text = stringResource(QrezzyRes.string.app_copyright),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontWeight = FontWeight.Medium,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun FooterText(text: String, style: TextStyle) {
    Text(text = text, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.ExtraBold, style = style)
}

private object SettingsListFooterDefaults {
    object Border {
        val width = 0.5.dp
        const val ALPHA = 0.5f
    }

    const val BACKGROUND_ALPHA = 0.5f
    val contentPadding = BrutalSpacing.Space16
    val contentSpacing = BrutalSpacing.Space16
    val textSpacing = BrutalSpacing.Space6
    val smallSpacing = 5.dp
    val tinySpacing = 3.dp
}
