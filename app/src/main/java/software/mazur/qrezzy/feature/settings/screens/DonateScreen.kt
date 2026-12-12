package software.mazur.qrezzy.feature.settings.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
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
import software.mazur.qrezzy.core.designsystem.components.QrezzyRateApp

@Composable
fun DonateScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    Column(modifier = Modifier.padding(horizontal = DonateScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.donate_screen_title),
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
        QrezzyAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = DonateScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(DonateScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_donate),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = DonateScreenDefaults.imageTopPadding)
                            .height(DonateScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.donate_support_section_title)) {
                        Column {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_coffee),
                                title = stringResource(R.string.donate_buy_coffee_title),
                                subtitle = stringResource(R.string.donate_buy_coffee_subtitle),
                                iconSize = BrutalIconSize.Size40,
                                showDivider = false,
                                onClick = { openBuyMeACoffee(context) }
                            )
                        }
                    }
                }
                item {
                    QrezzyRateApp(title = stringResource(R.string.donate_other_support_title))
                }
                item { Spacer(modifier = Modifier.height(DonateScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private fun openBuyMeACoffee(context: Context) {
    val intent = Intent(
        Intent.ACTION_VIEW,
        DonateScreenDefaults.BUY_ME_A_COFFEE_URL.toUri()
    )
    context.startActivity(intent)
}

private object DonateScreenDefaults {
    const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/slawek_mazur"
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
