package software.mazur.qrezzy.composeapp.feature.history.model

import software.mazur.qrezzy.domain.qr.model.QrSource

enum class SharedHistoryTab(val source: QrSource?) {
    ALL(source = null),
    SCANNED(source = QrSource.SCANNED),
    GENERATED(source = QrSource.GENERATED)
}
