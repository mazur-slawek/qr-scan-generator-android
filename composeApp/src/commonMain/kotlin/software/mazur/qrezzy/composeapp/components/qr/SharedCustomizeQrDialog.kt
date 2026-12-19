package software.mazur.qrezzy.composeapp.components.qr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalButton
import software.mazur.brutalkit.BrutalIconSize
import software.mazur.brutalkit.BrutalListSection
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.brutalkit.BrutalTheme
import software.mazur.brutalkit.BrutalTopBar
import software.mazur.brutalkit.BrutalTopBarButton
import software.mazur.brutalkit.resources.BrutalResources
import software.mazur.brutalkit.resources.ic_close
import software.mazur.brutalkit.resources.qr_dots
import software.mazur.brutalkit.resources.qr_error_correction
import software.mazur.brutalkit.resources.qr_rounded
import software.mazur.brutalkit.resources.qr_square
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.common_close
import software.mazur.qrezzy.composeapp.resources.customize_qr_apply
import software.mazur.qrezzy.composeapp.resources.customize_qr_background_color
import software.mazur.qrezzy.composeapp.resources.customize_qr_dense_pattern_fallback_notice
import software.mazur.qrezzy.composeapp.resources.customize_qr_error_correction
import software.mazur.qrezzy.composeapp.resources.customize_qr_error_high
import software.mazur.qrezzy.composeapp.resources.customize_qr_error_low
import software.mazur.qrezzy.composeapp.resources.customize_qr_error_medium
import software.mazur.qrezzy.composeapp.resources.customize_qr_error_quartile
import software.mazur.qrezzy.composeapp.resources.customize_qr_low_contrast_error
import software.mazur.qrezzy.composeapp.resources.customize_qr_pattern_dots
import software.mazur.qrezzy.composeapp.resources.customize_qr_pattern_rounded
import software.mazur.qrezzy.composeapp.resources.customize_qr_pattern_square
import software.mazur.qrezzy.composeapp.resources.customize_qr_pattern_style
import software.mazur.qrezzy.composeapp.resources.customize_qr_qr_color
import software.mazur.qrezzy.composeapp.resources.customize_qr_reset
import software.mazur.qrezzy.composeapp.resources.customize_qr_save
import software.mazur.qrezzy.composeapp.resources.customize_qr_subtitle
import software.mazur.qrezzy.composeapp.resources.customize_qr_title
import software.mazur.qrezzy.composeapp.resources.qrezzy_sparkles
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@Suppress("LongParameterList")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedCustomizeQrDialog(
    imageBitmap: ImageBitmap?,
    style: QrStyle,
    isEditMode: Boolean,
    onQrColorSelected: (Long) -> Unit,
    onBackgroundColorSelected: (Long) -> Unit,
    onPatternStyleSelected: (QrPatternStyle) -> Unit,
    onErrorCorrectionSelected: (QrErrorCorrection) -> Unit,
    onCancelClick: () -> Unit,
    onResetClick: () -> Unit,
    onApplyClick: () -> Unit,
    isApplyEnabled: Boolean = style.hasSufficientContrast(),
    showDensePatternFallbackNotice: Boolean = false
) {
    val hasLowContrast = !style.hasSufficientContrast()
    BasicAlertDialog(
        onDismissRequest = onCancelClick,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = SharedCustomizeQrDialogDefaults.Container.outerVerticalPadding,
                    horizontal = SharedCustomizeQrDialogDefaults.Container.outerHorizontalPadding
                )
                .background(
                    color = MaterialTheme.colorScheme.background,
                    shape = SharedCustomizeQrDialogDefaults.Container.shape
                )
                .border(
                    color = MaterialTheme.colorScheme.surfaceDim,
                    shape = SharedCustomizeQrDialogDefaults.Container.shape,
                    width = SharedCustomizeQrDialogDefaults.Container.borderWidth
                )
                .clip(SharedCustomizeQrDialogDefaults.Container.shape)
                .padding(SharedCustomizeQrDialogDefaults.Container.contentPadding)
        ) {
            BrutalTopBar(
                title = stringResource(QrezzyRes.string.customize_qr_title),
                subtitle = stringResource(QrezzyRes.string.customize_qr_subtitle),
                titleIcon = painterResource(QrezzyRes.drawable.qrezzy_sparkles)
            ) {
                BrutalTopBarButton(
                    label = stringResource(QrezzyRes.string.common_close),
                    onClick = onCancelClick,
                    iconPainter = painterResource(BrutalResources.drawable.ic_close),
                    iconTint = MaterialTheme.colorScheme.onSurface
                )
            }
            SharedQrPreview(imageBitmap = imageBitmap)
            LazyColumn(modifier = Modifier.weight(SharedCustomizeQrDialogDefaults.CONTENT_WEIGHT, fill = false)) {
                item { Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Section.firstTopSpacing)) }
                item {
                    CustomizeQrColorSelector(
                        title = stringResource(QrezzyRes.string.customize_qr_qr_color),
                        colors = SharedCustomizeQrDialogDefaults.Colors.qrColors,
                        selectedColor = style.qrColor,
                        onColorSelected = onQrColorSelected
                    )
                }
                item { Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Section.spacing)) }
                item {
                    CustomizeQrColorSelector(
                        title = stringResource(QrezzyRes.string.customize_qr_background_color),
                        colors = SharedCustomizeQrDialogDefaults.Colors.backgroundColors,
                        selectedColor = style.backgroundColor,
                        onColorSelected = onBackgroundColorSelected
                    )
                }
                item { Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Section.spacing)) }
                item {
                    CustomizeQrPatternSelector(
                        selectedPatternStyle = style.patternStyle,
                        onPatternStyleSelected = onPatternStyleSelected
                    )
                }
                item { Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Section.spacing)) }
                item {
                    CustomizeQrErrorCorrectionSelector(
                        selectedErrorCorrection = style.errorCorrection,
                        onErrorCorrectionSelected = onErrorCorrectionSelected
                    )
                }
                item { Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Section.bottomSpacing)) }
            }
            if (hasLowContrast) {
                Text(
                    text = stringResource(QrezzyRes.string.customize_qr_low_contrast_error),
                    color = BrutalTheme.accents.pinkDark,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = SharedCustomizeQrDialogDefaults.Actions.feedbackBottomPadding)
                )
            } else if (showDensePatternFallbackNotice) {
                Text(
                    text = stringResource(QrezzyRes.string.customize_qr_dense_pattern_fallback_notice),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = SharedCustomizeQrDialogDefaults.Actions.feedbackBottomPadding)
                )
            }
            CustomizeQrActions(
                isEditMode = isEditMode,
                isApplyEnabled = isApplyEnabled && !hasLowContrast,
                onResetClick = onResetClick,
                onApplyClick = onApplyClick
            )
        }
    }
}

@Composable
private fun CustomizeQrColorSelector(title: String, selectedColor: Long, colors: List<QrColorOption>, onColorSelected: (Long) -> Unit) {
    BrutalListSection(title = title) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(all = SharedCustomizeQrDialogDefaults.Selector.spacing),
            horizontalArrangement = Arrangement.spacedBy(SharedCustomizeQrDialogDefaults.Selector.spacing)
        ) {
            colors.forEach { color ->
                CustomizeQrColorOption(
                    color = color,
                    isSelected = selectedColor == color.value,
                    onClick = { onColorSelected(color.value) }
                )
            }
        }
    }
}

@Composable
private fun CustomizeQrColorOption(color: QrColorOption, isSelected: Boolean, onClick: () -> Unit) {
    Spacer(
        modifier = Modifier
            .size(SharedCustomizeQrDialogDefaults.ColorOption.containerSize)
            .border(
                width = if (isSelected) {
                    SharedCustomizeQrDialogDefaults.ColorOption.selectedOuterBorderWidth
                } else {
                    SharedCustomizeQrDialogDefaults.ColorOption.outerBorderWidth
                },
                shape = SharedCustomizeQrDialogDefaults.ColorOption.containerShape,
                color = if (isSelected) BrutalTheme.accents.purpleDark else MaterialTheme.colorScheme.surfaceDim
            )
            .background(
                color = if (isSelected) BrutalTheme.accents.purple else Color.Transparent,
                shape = SharedCustomizeQrDialogDefaults.ColorOption.containerShape
            )
            .padding(
                all = if (isSelected) {
                    SharedCustomizeQrDialogDefaults.ColorOption.selectedInnerPadding
                } else {
                    SharedCustomizeQrDialogDefaults.ColorOption.defaultInnerPadding
                }
            )
            .background(
                color = Color(color.value),
                shape = if (isSelected) {
                    SharedCustomizeQrDialogDefaults.ColorOption.selectedColorShape
                } else {
                    SharedCustomizeQrDialogDefaults.ColorOption.containerShape
                }
            )
            .border(
                color = if (isSelected) MaterialTheme.colorScheme.surfaceDim else Color.Transparent,
                width = if (isSelected) {
                    SharedCustomizeQrDialogDefaults.ColorOption.selectedInnerBorderWidth
                } else {
                    SharedCustomizeQrDialogDefaults.ColorOption.defaultInnerBorderWidth
                },
                shape = SharedCustomizeQrDialogDefaults.ColorOption.selectedColorShape
            )
            .clip(SharedCustomizeQrDialogDefaults.ColorOption.containerShape)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun CustomizeQrPatternSelector(selectedPatternStyle: QrPatternStyle, onPatternStyleSelected: (QrPatternStyle) -> Unit) {
    BrutalListSection(title = stringResource(QrezzyRes.string.customize_qr_pattern_style)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(all = SharedCustomizeQrDialogDefaults.Selector.spacing),
            horizontalArrangement = Arrangement.spacedBy(SharedCustomizeQrDialogDefaults.Selector.spacing)
        ) {
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_square,
                titleRes = QrezzyRes.string.customize_qr_pattern_square,
                isSelected = selectedPatternStyle == QrPatternStyle.SQUARE,
                onClick = { onPatternStyleSelected(QrPatternStyle.SQUARE) }
            )
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_rounded,
                titleRes = QrezzyRes.string.customize_qr_pattern_rounded,
                isSelected = selectedPatternStyle == QrPatternStyle.ROUNDED,
                onClick = { onPatternStyleSelected(QrPatternStyle.ROUNDED) }
            )
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_dots,
                titleRes = QrezzyRes.string.customize_qr_pattern_dots,
                isSelected = selectedPatternStyle == QrPatternStyle.DOTS,
                onClick = { onPatternStyleSelected(QrPatternStyle.DOTS) }
            )
        }
    }
}

@Composable
private fun CustomizeQrErrorCorrectionSelector(
    selectedErrorCorrection: QrErrorCorrection,
    onErrorCorrectionSelected: (QrErrorCorrection) -> Unit
) {
    BrutalListSection(title = stringResource(QrezzyRes.string.customize_qr_error_correction)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(all = SharedCustomizeQrDialogDefaults.Selector.spacing),
            horizontalArrangement = Arrangement.spacedBy(SharedCustomizeQrDialogDefaults.Selector.spacing)
        ) {
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_error_correction,
                titleRes = QrezzyRes.string.customize_qr_error_low,
                isSelected = selectedErrorCorrection == QrErrorCorrection.LOW,
                onClick = { onErrorCorrectionSelected(QrErrorCorrection.LOW) }
            )
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_error_correction,
                titleRes = QrezzyRes.string.customize_qr_error_medium,
                isSelected = selectedErrorCorrection == QrErrorCorrection.MEDIUM,
                onClick = { onErrorCorrectionSelected(QrErrorCorrection.MEDIUM) }
            )
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_error_correction,
                titleRes = QrezzyRes.string.customize_qr_error_quartile,
                isSelected = selectedErrorCorrection == QrErrorCorrection.QUARTILE,
                onClick = { onErrorCorrectionSelected(QrErrorCorrection.QUARTILE) }
            )
            CustomizeQrOption(
                iconRes = BrutalResources.drawable.qr_error_correction,
                titleRes = QrezzyRes.string.customize_qr_error_high,
                isSelected = selectedErrorCorrection == QrErrorCorrection.HIGH,
                onClick = { onErrorCorrectionSelected(QrErrorCorrection.HIGH) }
            )
        }
    }
}

@Composable
private fun CustomizeQrOption(iconRes: DrawableResource, titleRes: StringResource, isSelected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .width(SharedCustomizeQrDialogDefaults.Option.width)
            .height(SharedCustomizeQrDialogDefaults.Option.height)
            .border(
                width = SharedCustomizeQrDialogDefaults.Option.borderWidth,
                shape = SharedCustomizeQrDialogDefaults.Option.shape,
                color = if (isSelected) BrutalTheme.accents.purpleDark else MaterialTheme.colorScheme.onSurfaceVariant
            )
            .background(
                color = if (isSelected) BrutalTheme.accents.purple else Color.Transparent,
                shape = SharedCustomizeQrDialogDefaults.Option.shape
            )
            .clip(SharedCustomizeQrDialogDefaults.Option.shape)
            .clickable(onClick = onClick)
            .padding(
                vertical = SharedCustomizeQrDialogDefaults.Option.verticalPadding,
                horizontal = SharedCustomizeQrDialogDefaults.Option.horizontalPadding
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(BrutalIconSize.Size32)
        )
        Spacer(modifier = Modifier.width(SharedCustomizeQrDialogDefaults.Option.iconTextSpacing))
        Text(
            text = stringResource(titleRes),
            color = if (isSelected) MaterialTheme.colorScheme.inverseOnSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.weight(SharedCustomizeQrDialogDefaults.CONTENT_WEIGHT)
        )
    }
}

@Composable
private fun CustomizeQrActions(isEditMode: Boolean, isApplyEnabled: Boolean, onResetClick: () -> Unit, onApplyClick: () -> Unit) {
    BrutalButton(
        text = stringResource(if (isEditMode) QrezzyRes.string.customize_qr_save else QrezzyRes.string.customize_qr_apply),
        elevation = SharedCustomizeQrDialogDefaults.Actions.buttonElevation,
        enabled = isApplyEnabled,
        onClick = onApplyClick
    )
    Spacer(modifier = Modifier.height(SharedCustomizeQrDialogDefaults.Actions.buttonSpacing))
    BrutalButton(
        text = stringResource(QrezzyRes.string.customize_qr_reset),
        containerColor = BrutalTheme.accents.yellow,
        depthColor = BrutalTheme.accents.pinkDark,
        elevation = SharedCustomizeQrDialogDefaults.Actions.buttonElevation,
        onClick = onResetClick
    )
}

private data class QrColorOption(val value: Long)

private object SharedCustomizeQrDialogDefaults {
    const val CONTENT_WEIGHT = 1f

    object Container {
        val shape = ShapeDefaults.Large
        val outerHorizontalPadding = BrutalSpacing.Space16
        val outerVerticalPadding = 5.dp
        val contentPadding = BrutalSpacing.Space16
        val borderWidth = 2.dp
    }

    object Section {
        val firstTopSpacing = BrutalSpacing.Space8
        val spacing = BrutalSpacing.Space16
        val bottomSpacing = BrutalSpacing.Space32
    }

    object Selector {
        val spacing = BrutalSpacing.Space10
    }

    object ColorOption {
        val containerSize = 48.dp
        val containerShape = ShapeDefaults.Medium
        val selectedColorShape = RoundedCornerShape(9.dp)
        val outerBorderWidth = 1.dp
        val selectedOuterBorderWidth = 1.5.dp
        val defaultInnerPadding = BrutalSpacing.None
        val selectedInnerPadding = 5.dp
        val defaultInnerBorderWidth = 0.dp
        val selectedInnerBorderWidth = 1.5.dp
    }

    object Option {
        val width = 112.dp
        val height = 48.dp
        val shape = ShapeDefaults.Medium
        val borderWidth = 2.dp
        val verticalPadding = BrutalSpacing.Space8
        val horizontalPadding = BrutalSpacing.Space10
        val iconTextSpacing = BrutalSpacing.Space8
    }

    object Actions {
        val buttonSpacing = BrutalSpacing.Space8
        val buttonElevation = 0.dp
        val feedbackBottomPadding = BrutalSpacing.Space8
    }

    object Colors {
        val qrColors = listOf(
            0xFF000000, 0xFF212121, 0xFF424242, 0xFF607D8B, 0xFF455A64, 0xFF7A3DE0, 0xFF8B5CF6, 0xFF673AB7, 0xFF512DA8,
            0xFFF54081, 0xFFEC4899, 0xFFE91E63, 0xFFC2185B, 0xFF25AD67, 0xFF10B981, 0xFF4CAF50, 0xFF2E7D32, 0xFF2196F3,
            0xFF3B82F6, 0xFF1976D2, 0xFF0D47A1, 0xFF00BCD4, 0xFF0097A7, 0xFFFF9800, 0xFFF57C00, 0xFFFFC107, 0xFFFFEB3B,
            0xFFE53935, 0xFFD32F2F, 0xFFB71C1C, 0xFF795548, 0xFF5D4037
        ).map(::QrColorOption)
        val backgroundColors = listOf(
            0xFFFFFFFF, 0xFFF8FAFC, 0xFFF5F5F5, 0xFFE0E0E0, 0xFFFFF8E1, 0xFFFFFDE7, 0xFFFFF3E0, 0xFFFFE0B2, 0xFFFFF7ED,
            0xFFFFEDD5, 0xFFFCE4EC, 0xFFF8BBD0, 0xFFFDF2F8, 0xFFFCE7F3, 0xFFEDE7F6, 0xFFD1C4E9, 0xFFF5F3FF, 0xFFEDE9FE,
            0xFFE8F5E9, 0xFFC8E6C9, 0xFFECFDF5, 0xFFD1FAE5, 0xFFE0F7FA, 0xFFB2EBF2, 0xFFE3F2FD, 0xFFBBDEFB, 0xFFEFF6FF,
            0xFFDBEAFE, 0xFFFFEBEE, 0xFFFFCDD2, 0xFFFBE9E7, 0xFFFFCCBC
        ).map(::QrColorOption)
    }
}
