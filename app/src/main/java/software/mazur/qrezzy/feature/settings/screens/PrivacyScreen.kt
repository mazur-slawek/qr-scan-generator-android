package software.mazur.qrezzy.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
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
import software.mazur.brutalkit.resources.ic_delete
import software.mazur.brutalkit.resources.ic_share
import software.mazur.qrezzy.R
import software.mazur.qrezzy.core.designsystem.components.QrezzyAnimatedStars
import software.mazur.qrezzy.core.designsystem.theme.QrezzyMintDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPinkDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPurpleDark
import software.mazur.qrezzy.core.designsystem.theme.QrezzyYellowDark

@Composable
fun PrivacyScreen(onBackClick: () -> Unit) {
    Column(modifier = Modifier.padding(horizontal = PrivacyScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.privacy_screen_title),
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
        QrezzyAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = PrivacyScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(PrivacyScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_privacy),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = PrivacyScreenDefaults.imageTopPadding)
                            .height(PrivacyScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.privacy_screen_subtitle)) {
                        Column {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_privacy),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.privacy_data_collect_title),
                                subtitle = stringResource(R.string.privacy_data_collect_subtitle),
                                iconBackgroundColor = QrezzyMintDark
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_list),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.privacy_data_usage_title),
                                subtitle = stringResource(R.string.privacy_data_usage_subtitle),
                                iconBackgroundColor = QrezzyPurpleDark
                            )
                            BrutalListItem(
                                iconPainter = brutalPainterResource(BrutalResources.drawable.ic_share),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.privacy_data_sharing_title),
                                subtitle = stringResource(R.string.privacy_data_sharing_subtitle),
                                iconBackgroundColor = QrezzyMintDark
                            )
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_lock),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.privacy_data_security_title),
                                subtitle = stringResource(R.string.privacy_data_security_subtitle),
                                iconBackgroundColor = QrezzyYellowDark
                            )
                            BrutalListItem(
                                iconPainter = brutalPainterResource(BrutalResources.drawable.ic_delete),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.privacy_data_deletion_title),
                                subtitle = stringResource(R.string.privacy_data_deletion_subtitle),
                                iconBackgroundColor = QrezzyPinkDark
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(PrivacyScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private object PrivacyScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
