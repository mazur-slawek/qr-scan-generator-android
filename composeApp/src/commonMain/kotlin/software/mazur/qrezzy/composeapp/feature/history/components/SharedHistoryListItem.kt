package software.mazur.qrezzy.composeapp.feature.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.qrezzy.composeapp.components.SharedCheckCircle
import software.mazur.qrezzy.composeapp.components.SharedCircle
import software.mazur.qrezzy.composeapp.components.SharedKeyboardArrowRight
import software.mazur.qrezzy.composeapp.components.SharedStar
import software.mazur.qrezzy.composeapp.components.SharedStarBorder
import software.mazur.qrezzy.composeapp.components.qr.readableLabel
import software.mazur.qrezzy.composeapp.components.qr.sharedUi
import software.mazur.qrezzy.composeapp.feature.history.mapper.toLabelRes
import software.mazur.qrezzy.composeapp.platform.formatHistoryItemTime
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_add_favorite
import software.mazur.qrezzy.composeapp.resources.accessibility_remove_favorite
import software.mazur.qrezzy.domain.qr.model.Qr

@Composable
fun SharedHistoryListItem(qr: Qr, isDeleteModeEnabled: Boolean, isSelected: Boolean, onClick: () -> Unit, onFavoriteClick: () -> Unit) {
    val qrTypeUi = qr.type.sharedUi
    val sourceLabel = stringResource(qr.source.toLabelRes())
    val subtitle = "$sourceLabel • ${formatHistoryItemTime(qr.createdAt)}"

    Button(
        onClick = onClick,
        contentPadding = PaddingValues.Zero,
        shape = RoundedCornerShape(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = qrTypeUi.containerColor
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(SharedHistoryListItemDefaults.contentPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = qrTypeUi.icon,
                contentDescription = stringResource(qrTypeUi.labelRes),
                tint = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier
                    .border(
                        width = SharedHistoryListItemDefaults.Icon.borderWidth,
                        color = qrTypeUi.containerColor,
                        shape = ShapeDefaults.Small
                    )
                    .shadow(elevation = SharedHistoryListItemDefaults.Icon.elevation, shape = ShapeDefaults.Small)
                    .background(color = qrTypeUi.contentColor, shape = ShapeDefaults.Small)
                    .padding(SharedHistoryListItemDefaults.Icon.padding)
                    .size(BrutalIconSize.Size24)
            )

            Spacer(modifier = Modifier.width(SharedHistoryListItemDefaults.iconTextSpacing))

            Column(modifier = Modifier.weight(SharedHistoryListItemDefaults.TEXT_WEIGHT)) {
                Text(
                    text = qr.readableLabel,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = SharedHistoryListItemDefaults.TITLE_MAX_LINES
                )

                Spacer(modifier = Modifier.height(SharedHistoryListItemDefaults.textSpacing))

                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = SharedHistoryListItemDefaults.SUBTITLE_MAX_LINES
                )
            }

            Spacer(modifier = Modifier.width(SharedHistoryListItemDefaults.iconTextSpacing))

            HistoryTrailingIcon(
                isDeleteModeEnabled = isDeleteModeEnabled,
                isSelected = isSelected,
                isFavorite = qr.isFavorite,
                onFavoriteClick = onFavoriteClick
            )
        }
    }
}

@Composable
private fun HistoryTrailingIcon(isDeleteModeEnabled: Boolean, isSelected: Boolean, isFavorite: Boolean, onFavoriteClick: () -> Unit) {
    if (isDeleteModeEnabled) {
        Icon(
            imageVector = if (isSelected) SharedCheckCircle else SharedCircle,
            tint = if (isSelected) BrutalTheme.accents.pinkDark else MaterialTheme.colorScheme.onSurfaceVariant,
            contentDescription = null,
            modifier = Modifier.size(BrutalIconSize.Size24)
        )
    } else {
        val favoriteLabel = stringResource(
            if (isFavorite) QrezzyRes.string.accessibility_remove_favorite else QrezzyRes.string.accessibility_add_favorite
        )
        IconButton(
            onClick = onFavoriteClick,
            modifier = Modifier
                .padding(end = BrutalSpacing.Space10)
                .size(SharedHistoryListItemDefaults.favoriteButtonSize)
        ) {
            Icon(
                imageVector = if (isFavorite) SharedStar else SharedStarBorder,
                tint = if (isFavorite) BrutalTheme.accents.yellowDark else MaterialTheme.colorScheme.onSurfaceVariant,
                contentDescription = favoriteLabel,
                modifier = Modifier.size(BrutalIconSize.Size24)
            )
        }
        Icon(
            imageVector = SharedKeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(BrutalIconSize.Size24)
        )
    }
}

private object SharedHistoryListItemDefaults {
    val contentPadding = BrutalSpacing.Space16
    val iconTextSpacing = BrutalSpacing.Space16
    val textSpacing = BrutalSpacing.Space2
    val favoriteButtonSize = 36.dp
    const val TEXT_WEIGHT = 1f
    const val TITLE_MAX_LINES = 1
    const val SUBTITLE_MAX_LINES = 1

    object Icon {
        val borderWidth = 1.5.dp
        val elevation = 1.5.dp
        val padding = BrutalSpacing.Space8
    }
}
