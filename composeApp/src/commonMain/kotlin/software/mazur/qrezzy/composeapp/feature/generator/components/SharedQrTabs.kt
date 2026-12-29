package software.mazur.qrezzy.composeapp.feature.generator.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.composeapp.components.qr.sharedUi
import software.mazur.qrezzy.composeapp.feature.generator.mapper.toQrType
import software.mazur.qrezzy.composeapp.feature.generator.model.SharedQrInput
import software.mazur.qrezzy.composeapp.feature.generator.model.isSameTypeAs
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.generator_select_qr_type

@Composable
fun SharedQrTypeTabs(qrInputs: List<SharedQrInput>, selectedQrInput: SharedQrInput, onQrInputSelected: (SharedQrInput) -> Unit) {
    val scrollState = rememberScrollState()

    LaunchedEffect(qrInputs.size) {
        delay(SharedQrTypeTabsDefaults.HINT_INITIAL_DELAY_MS.milliseconds)
        if (scrollState.maxValue > 0) {
            scrollState.animateScrollTo(
                value = scrollState.maxValue,
                animationSpec = tween(durationMillis = SharedQrTypeTabsDefaults.HINT_SCROLL_DURATION_MS)
            )
            delay(SharedQrTypeTabsDefaults.HINT_PAUSE_DELAY_MS.milliseconds)
            scrollState.animateScrollTo(
                value = 0,
                animationSpec = tween(durationMillis = SharedQrTypeTabsDefaults.HINT_SCROLL_DURATION_MS)
            )
        }
    }

    BrutalListSection(title = stringResource(QrezzyRes.string.generator_select_qr_type)) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(state = scrollState),
            verticalAlignment = Alignment.CenterVertically
        ) {
            qrInputs.forEach { input ->
                val typeUi = input.toQrType().sharedUi
                val isSelected = selectedQrInput.isSameTypeAs(input)
                Column(
                    modifier = Modifier
                        .padding(all = SharedQrTypeTabsDefaults.padding)
                        .width(SharedQrTypeTabsDefaults.width)
                        .height(SharedQrTypeTabsDefaults.height)
                        .border(
                            width = if (isSelected) {
                                SharedQrTypeTabsDefaults.selectedBorderWidth
                            } else {
                                SharedQrTypeTabsDefaults.defaultBorderWidth
                            },
                            color = if (isSelected) typeUi.containerColor else Color.Transparent,
                            shape = SharedQrTypeTabsDefaults.shape
                        )
                        .background(
                            color = if (isSelected) typeUi.contentColor else Color.Transparent,
                            shape = SharedQrTypeTabsDefaults.shape
                        )
                        .clip(shape = SharedQrTypeTabsDefaults.shape)
                        .clickable(onClick = { onQrInputSelected(input) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = typeUi.icon,
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.inverseOnSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(BrutalIconSize.Size24)
                    )
                    Spacer(modifier = Modifier.height(SharedQrTypeTabsDefaults.iconTextSpacing))
                    Text(
                        text = stringResource(typeUi.labelRes),
                        maxLines = SharedQrTypeTabsDefaults.LABEL_MAX_LINES,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.inverseOnSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private object SharedQrTypeTabsDefaults {
    val height = 60.dp
    val width = 70.dp
    val padding = 2.5.dp
    val shape = RoundedCornerShape(8.dp)
    val iconTextSpacing = BrutalSpacing.Space2
    val selectedBorderWidth = 1.dp
    val defaultBorderWidth = 0.dp
    const val LABEL_MAX_LINES = 1
    const val HINT_INITIAL_DELAY_MS = 600
    const val HINT_PAUSE_DELAY_MS = 250
    const val HINT_SCROLL_DURATION_MS = 700
}
