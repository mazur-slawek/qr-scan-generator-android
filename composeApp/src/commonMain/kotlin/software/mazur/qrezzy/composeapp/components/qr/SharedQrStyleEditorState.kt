package software.mazur.qrezzy.composeapp.components.qr

import androidx.compose.runtime.Immutable
import software.mazur.qrezzy.domain.qr.model.style.QrErrorCorrection
import software.mazur.qrezzy.domain.qr.model.style.QrPatternStyle
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

@Immutable
data class SharedQrStyleEditorState(
    val appliedStyle: QrStyle = QrStyle(),
    val draftStyle: QrStyle = QrStyle(),
    val isDialogVisible: Boolean = false
) {
    fun open(): SharedQrStyleEditorState = copy(
        draftStyle = appliedStyle,
        isDialogVisible = true
    )

    fun dismiss(): SharedQrStyleEditorState = copy(isDialogVisible = false)

    fun resetDraft(): SharedQrStyleEditorState = copy(draftStyle = QrStyle())

    fun applyDraft(): SharedQrStyleEditorState = copy(
        appliedStyle = draftStyle,
        isDialogVisible = false
    )

    fun updateQrColor(color: Long): SharedQrStyleEditorState = copy(draftStyle = draftStyle.copy(qrColor = color))

    fun updateBackgroundColor(color: Long): SharedQrStyleEditorState = copy(draftStyle = draftStyle.copy(backgroundColor = color))

    fun updatePatternStyle(patternStyle: QrPatternStyle): SharedQrStyleEditorState =
        copy(draftStyle = draftStyle.copy(patternStyle = patternStyle))

    fun updateErrorCorrection(errorCorrection: QrErrorCorrection): SharedQrStyleEditorState =
        copy(draftStyle = draftStyle.copy(errorCorrection = errorCorrection))
}
