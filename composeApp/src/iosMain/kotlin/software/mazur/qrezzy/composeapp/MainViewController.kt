package software.mazur.qrezzy.composeapp

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSLog
import platform.UIKit.UIViewController
import software.mazur.qrezzy.composeapp.feature.history.DebugHistoryFixtureSeeder
import software.mazur.qrezzy.di.IosAppGraph
import software.mazur.qrezzy.di.createIosAppGraph
import software.mazur.qrezzy.domain.qr.usecase.GetQrByIdUseCase
import software.mazur.qrezzy.domain.qr.usecase.ObserveQrItemsUseCase
import software.mazur.qrezzy.domain.qr.usecase.SaveQrUseCase

private object IosAppContainer {
    val graph: IosAppGraph by lazy { createIosAppGraph() }
    val observeQrItemsUseCase: ObserveQrItemsUseCase by lazy { ObserveQrItemsUseCase(graph.qrRepository) }
    val getQrByIdUseCase: GetQrByIdUseCase by lazy { GetQrByIdUseCase(graph.qrRepository) }
    val saveQrUseCase: SaveQrUseCase by lazy { SaveQrUseCase(graph.qrRepository) }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController = createMainViewController(
    seedDebugFixture = false,
    initialDebugHistoryId = null
)

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun DebugMainViewController(seedFixture: Boolean, hasInitialHistoryId: Boolean, initialHistoryId: Long): UIViewController =
    createMainViewController(
        seedDebugFixture = seedFixture,
        initialDebugHistoryId = if (hasInitialHistoryId) initialHistoryId else null
    )

private fun createMainViewController(seedDebugFixture: Boolean, initialDebugHistoryId: Long?): UIViewController = ComposeUIViewController {
    if (seedDebugFixture) {
        LaunchedEffect(Unit) {
            val fixtureId = DebugHistoryFixtureSeeder.seedOnceIfMissing(
                observeQrItemsUseCase = IosAppContainer.observeQrItemsUseCase,
                saveQrUseCase = IosAppContainer.saveQrUseCase
            )
            NSLog("QREZZY_DEBUG_FIXTURE_ID=$fixtureId")
        }
    }

    QrezzyHistoryApp(
        observeQrItemsUseCase = IosAppContainer.observeQrItemsUseCase,
        getQrByIdUseCase = IosAppContainer.getQrByIdUseCase,
        initialDebugHistoryId = initialDebugHistoryId
    )
}
