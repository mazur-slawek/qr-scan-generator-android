package software.mazur.qrezzy.composeapp.feature.settings.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_back
import software.mazur.qrezzy.composeapp.components.SharedOverlayTopBarContainer
import software.mazur.qrezzy.composeapp.feature.home.LocalHomeBottomBarOverlayPadding
import software.mazur.qrezzy.composeapp.platform.SharedTopBarButton
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_back
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles

@Composable
internal fun SharedSettingsSubScreenScaffold(
    title: String,
    mascot: DrawableResource,
    onBackClick: () -> Unit,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val bottomOverlayPadding = LocalHomeBottomBarOverlayPadding.current
    SharedOverlayTopBarContainer(
        horizontalPadding = SettingsSubScreenDefaults.horizontalPadding,
        topBar = {
            BrutalTopBar(
                title = title,
                titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles),
                navigation = {
                    SharedTopBarButton(
                        onClick = onBackClick,
                        iconPainter = painterResource(BrutalResources.drawable.ic_back),
                        label = stringResource(QrezzyRes.string.accessibility_back),
                        iconTint = MaterialTheme.colorScheme.onSurface
                    )
                }
            )
        }
    ) { topContentPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            BrutalAnimatedStars(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                starsCount = SettingsSubScreenDefaults.STARS_COUNT
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(SettingsSubScreenDefaults.itemSpacing),
                    contentPadding = PaddingValues(
                        top = topContentPadding,
                        bottom = if (bottomContent == null) bottomOverlayPadding else 0.dp
                    )
                ) {
                    item {
                        Image(
                            painter = painterResource(mascot),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = SettingsSubScreenDefaults.imageTopPadding)
                                .height(SettingsSubScreenDefaults.imageHeight),
                            contentDescription = null
                        )
                    }
                    content()
                    item { Spacer(modifier = Modifier.height(SettingsSubScreenDefaults.itemSpacing)) }
                }
            }
            bottomContent?.invoke(this)
            if (bottomContent != null && bottomOverlayPadding > 0.dp) {
                Spacer(modifier = Modifier.height(bottomOverlayPadding))
            }
        }
    }
}

private object SettingsSubScreenDefaults {
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
