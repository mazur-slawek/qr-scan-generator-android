package software.mazur.qrezzy.composeapp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import software.mazur.brutalkit.BrutalTheme
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryNavHost
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase

@Composable
fun QrezzyHistoryApp(
    observeQrItemsUseCase: ObserveQrItemsUseCase,
    getQrByIdUseCase: GetQrByIdUseCase,
    initialDebugHistoryId: Long? = null
) {
    BrutalTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            SharedHistoryNavHost(
                observeQrItemsUseCase = observeQrItemsUseCase,
                getQrByIdUseCase = getQrByIdUseCase,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                initialDebugHistoryId = initialDebugHistoryId
            )
        }
    }
}
