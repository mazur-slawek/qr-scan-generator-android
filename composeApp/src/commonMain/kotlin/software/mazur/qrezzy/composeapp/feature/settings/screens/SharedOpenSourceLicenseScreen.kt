package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.qrezzy_mascot_open_source_license
import software.mazur.qrezzy.composeapp.components.SharedSettingsIcons
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.open_source_license_apache_2
import software.mazur.qrezzy.composeapp.resources.open_source_license_mlkit_barcode_title
import software.mazur.qrezzy.composeapp.resources.open_source_license_mlkit_barcode_version
import software.mazur.qrezzy.composeapp.resources.open_source_license_zxing_title
import software.mazur.qrezzy.composeapp.resources.open_source_license_zxing_version
import software.mazur.qrezzy.composeapp.resources.open_source_screen_subtitle
import software.mazur.qrezzy.composeapp.resources.open_source_screen_title

@Composable
fun SharedOpenSourceLicenseScreen(onBackClick: () -> Unit) {
    SharedSettingsSubScreenScaffold(
        title = stringResource(QrezzyRes.string.open_source_screen_title),
        mascot = BrutalResources.drawable.qrezzy_mascot_open_source_license,
        onBackClick = onBackClick
    ) {
        item {
            BrutalListSection(title = stringResource(QrezzyRes.string.open_source_screen_subtitle)) {
                Column {
                    BrutalListItem(
                        iconPainter = rememberVectorPainter(SharedSettingsIcons.QrCodeScannerOutlined),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.open_source_license_zxing_title),
                        subtitle = stringResource(QrezzyRes.string.open_source_license_apache_2),
                        trailing = {
                            LicenseVersionBadge(version = stringResource(QrezzyRes.string.open_source_license_zxing_version))
                        },
                        iconTintColor = BrutalTheme.accents.mintDark,
                        iconBackgroundColor = BrutalTheme.accents.mintDark
                    )
                    BrutalListItem(
                        iconPainter = rememberVectorPainter(SharedSettingsIcons.CenterFocusStrongOutlined),
                        iconSize = BrutalIconSize.Size40,
                        title = stringResource(QrezzyRes.string.open_source_license_mlkit_barcode_title),
                        subtitle = stringResource(QrezzyRes.string.open_source_license_apache_2),
                        trailing = {
                            LicenseVersionBadge(version = stringResource(QrezzyRes.string.open_source_license_mlkit_barcode_version))
                        },
                        iconTintColor = BrutalTheme.accents.pinkDark,
                        iconBackgroundColor = BrutalTheme.accents.pinkDark,
                        showDivider = false
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseVersionBadge(version: String) {
    Box(
        modifier = Modifier
            .background(
                color = BrutalTheme.accents.purpleDark.copy(alpha = BADGE_BACKGROUND_ALPHA),
                shape = ShapeDefaults.Small
            )
            .padding(
                horizontal = BrutalSpacing.Space6,
                vertical = BrutalSpacing.Space2
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = version,
            color = BrutalTheme.accents.purpleDark,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private const val BADGE_BACKGROUND_ALPHA = 0.12f
