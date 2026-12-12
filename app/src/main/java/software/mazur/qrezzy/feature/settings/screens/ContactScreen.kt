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
import software.mazur.qrezzy.core.designsystem.theme.QrezzyPurpleDark

@Composable
fun ContactScreen(onBackClick: () -> Unit) {
    val context = LocalContext.current
    val emailSubject = stringResource(R.string.contact_email_subject)
    Column(modifier = Modifier.padding(horizontal = ContactScreenDefaults.horizontalPadding)) {
        BrutalTopBar(
            title = stringResource(R.string.contact_screen_title),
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
        QrezzyAnimatedStars(modifier = Modifier.fillMaxSize(), starsCount = ContactScreenDefaults.STARS_COUNT) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(ContactScreenDefaults.itemSpacing)
            ) {
                item {
                    Image(
                        painter = painterResource(R.drawable.qrezzy_mascot_contact),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = ContactScreenDefaults.imageTopPadding)
                            .height(ContactScreenDefaults.imageHeight),
                        contentDescription = null
                    )
                }
                item {
                    BrutalListSection(title = stringResource(R.string.contact_screen_subtitle)) {
                        Column {
                            BrutalListItem(
                                iconPainter = painterResource(R.drawable.qrezzy_email),
                                iconSize = BrutalIconSize.Size40,
                                title = stringResource(R.string.contact_email_title),
                                subtitle = stringResource(R.string.contact_email_subtitle),
                                iconBackgroundColor = QrezzyPurpleDark,
                                showDivider = false,
                                onClick = { sendEmail(context = context, subject = emailSubject) }
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(ContactScreenDefaults.itemSpacing)) }
            }
        }
    }
}

private fun sendEmail(context: Context, subject: String) {
    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = "mailto:${ContactScreenDefaults.EMAIL_ADDRESS}".toUri()
        putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    context.startActivity(intent)
}

private object ContactScreenDefaults {
    const val EMAIL_ADDRESS = "slawek.mazur.software@gmail.com"
    const val STARS_COUNT = 150
    val horizontalPadding = BrutalSpacing.Space16
    val itemSpacing = BrutalSpacing.Space16
    val imageTopPadding = BrutalSpacing.Space16
    val imageHeight = 150.dp
}
