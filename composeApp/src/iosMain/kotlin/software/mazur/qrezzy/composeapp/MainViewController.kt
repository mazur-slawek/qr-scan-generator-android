package software.mazur.qrezzy.composeapp

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSLog
import platform.UIKit.UIViewController
import software.mazur.qrezzy.composeapp.feature.history.DebugHistoryFixtureSeeder
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryNavHost
import software.mazur.qrezzy.di.IosAppGraph
import software.mazur.qrezzy.di.createIosAppGraph

private object IosAppContainer {
    val graph: IosAppGraph by lazy { createIosAppGraph() }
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
    val graph = IosAppContainer.graph

    if (seedDebugFixture) {
        LaunchedEffect(Unit) {
            val fixtureId = DebugHistoryFixtureSeeder.seedOnceIfMissing(
                observeQrItemsUseCase = graph.observeQrItemsUseCase,
                saveQrUseCase = graph.saveQrUseCase
            )
            NSLog("QREZZY_DEBUG_FIXTURE_ID=$fixtureId")
        }
    }

    QrezzyRootApp(
        initializeAppSettingsUseCase = graph.initializeAppSettingsUseCase,
        observeAppSettingsUseCase = graph.observeAppSettingsUseCase,
        setOnboardingCompletedUseCase = graph.setOnboardingCompletedUseCase,
        homeContent = {
            SharedHistoryNavHost(
                observeQrItemsUseCase = graph.observeQrItemsUseCase,
                getQrByIdUseCase = graph.getQrByIdUseCase,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                initialDebugHistoryId = initialDebugHistoryId
            )
        }
    )
}
