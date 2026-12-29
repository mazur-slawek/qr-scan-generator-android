package software.mazur.qrezzy.composeapp.feature.history.model

import androidx.compose.runtime.Immutable
import software.mazur.qrezzy.domain.qr.model.Qr

@Immutable
data class SharedHistorySectionUi(val date: String, val items: List<Qr>)
