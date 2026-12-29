package software.mazur.qrezzy.composeapp.feature.settings.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_settings
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.qrezzy
import software.mazur.qrezzy.composeapp.resources.qrezzy_slogan
import software.mazur.qrezzy.composeapp.resources.qrezzy_slogan_dark
import software.mazur.qrezzy.composeapp.resources.settings_version_format

@Composable
fun SharedSettingsListHeaderCard(appVersionName: String, isDarkTheme: Boolean, modifier: Modifier = Modifier) {
    BrutalListSection(modifier = modifier.wrapContentSize()) {
        BrutalAnimatedStars(
            starsCount = SettingsListHeaderDefaults.STARS_COUNT,
            modifier = Modifier.height(SettingsListHeaderDefaults.headerHeight)
        ) {
            Row(
                modifier = Modifier.padding(all = SettingsListHeaderDefaults.padding),
                horizontalArrangement = Arrangement.spacedBy(SettingsListHeaderDefaults.contentSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .weight(SettingsListHeaderDefaults.LOGO_WEIGHT),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Image(
                            painter = painterResource(QrezzyRes.drawable.qrezzy),
                            contentDescription = null,
                            modifier = Modifier.height(SettingsListHeaderDefaults.logoHeight)
                        )
                        Image(
                            painter = painterResource(
                                if (isDarkTheme) QrezzyRes.drawable.qrezzy_slogan_dark else QrezzyRes.drawable.qrezzy_slogan
                            ),
                            modifier = Modifier
                                .padding(
                                    top = SettingsListHeaderDefaults.sloganTopSpacing,
                                    start = SettingsListHeaderDefaults.sloganStartPadding
                                )
                                .height(SettingsListHeaderDefaults.sloganHeight),
                            contentDescription = null
                        )
                    }
                    SharedAppVersionBadge(
                        appVersionName = appVersionName,
                        modifier = Modifier.padding(start = SettingsListHeaderDefaults.sloganStartPadding)
                    )
                }
                Image(
                    painter = painterResource(BrutalResources.drawable.qrezzy_mascot_settings),
                    contentDescription = null,
                    modifier = Modifier.fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun SharedAppVersionBadge(appVersionName: String, modifier: Modifier = Modifier) {
    Text(
        text = stringResource(QrezzyRes.string.settings_version_format, appVersionName),
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.ExtraBold,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier
            .background(
                color = BrutalTheme.accents.purple.copy(alpha = SettingsListHeaderDefaults.Version.BACKGROUND_ALPHA),
                shape = ShapeDefaults.ExtraLarge
            )
            .border(
                width = SettingsListHeaderDefaults.Version.borderWidth,
                color = BrutalTheme.accents.purpleDark,
                shape = ShapeDefaults.ExtraLarge
            )
            .padding(
                horizontal = SettingsListHeaderDefaults.Version.horizontalPadding,
                vertical = SettingsListHeaderDefaults.Version.verticalPadding
            )
    )
}

private object SettingsListHeaderDefaults {
    const val STARS_COUNT = 80
    const val LOGO_WEIGHT = 1f
    val padding = BrutalSpacing.Space16
    val headerHeight = 150.dp
    val logoHeight = 47.dp
    val sloganHeight = 13.dp
    val contentSpacing = BrutalSpacing.Space16
    val sloganTopSpacing = 13.dp
    val sloganStartPadding = BrutalSpacing.Space4

    object Version {
        const val BACKGROUND_ALPHA = 0.7f
        val borderWidth = 1.dp
        val horizontalPadding = BrutalSpacing.Space10
        val verticalPadding = 3.dp
    }
}
