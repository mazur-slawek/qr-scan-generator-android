package software.mazur.qrezzy.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource as brutalPainterResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListItem
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.theme.QrezzyMintDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPinkDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPurpleDark

@Composable
fun OpenSourceLicenseScreen(onBackClick: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = OpenSourceLicenseScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.open_source_screen_title),
            titleIcon = painterResource(R.drawable.qrezzy_sparkles),
            navigation = {
                BrutalTopBarButton(
                    onClick = onBackClick,
                    iconPainter = brutalPainterResource(BrutalResources.drawable.ic_back),
                    label = stringResource(R.string.accessibility_back),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
        )
        QrezzyAnimatedStars(
            modifier = Modifier.fillMaxSize(),
            starsCount = OpenSourceLicenseScreenDefaults.STARS_COUNT
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(OpenSourceLicenseScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_open_source_license),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = OpenSourceLicenseScreenDefaults.imageTopPadding)
                            .height(OpenSourceLicenseScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.open_source_screen_subtitle)) {
                        Column {
                            BrutalListItem(
                                iconPainter = rememberVectorPainter(Icons.Outlined.QrCodeScanner),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.open_source_license_zxing_title),
                                subtitle = stringResource(R.string.open_source_license_apache_2),
                                trailing = {
                                    LicenseVersionBadge(
                                        version = stringResource(R.string.open_source_license_zxing_version)
                                    )
                                },
                                iconTintColor = QrezzyMintDark,
                                iconBackgroundColor = QrezzyMintDark
                            )
                            BrutalListItem(
                                iconPainter = rememberVectorPainter(Icons.Outlined.CenterFocusStrong),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.open_source_license_mlkit_barcode_title),
                                subtitle = stringResource(R.string.open_source_license_apache_2),
                                trailing = {
                                    LicenseVersionBadge(
                                        version = stringResource(R.string.open_source_license_mlkit_barcode_version)
                                    )
                                },
                                iconTintColor = QrezzyPinkDark,
                                iconBackgroundColor = QrezzyPinkDark
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(OpenSourceLicenseScreenDefaults.itemSpacing)) }
            }
        }
    }
}

@Composable
private fun LicenseVersionBadge(version: String) {
    Box(
        modifier = Modifier
            .background(
                color = QrezzyPurpleDark.copy(alpha = OpenSourceLicenseScreenDefaults.Badge.BACKGROUND_ALPHA),
                shape = ShapeDefaults.Small
            )
            .padding(
                horizontal = OpenSourceLicenseScreenDefaults.Badge.horizontalPadding,
                vertical = OpenSourceLicenseScreenDefaults.Badge.verticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = version,
            color = QrezzyPurpleDark,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

private object OpenSourceLicenseScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp

    object Badge {
        val horizontalPadding = BrutalSpacing.Space6
        val verticalPadding = BrutalSpacing.Space2
        const val BACKGROUND_ALPHA = 0.12f
    }
}
