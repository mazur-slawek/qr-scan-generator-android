package software.mazur.qrezzy.di

import android.os.Bundle
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.enableSavedStateHandles
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import software.mazur.qrezzy.QrezzyApplication
import software.mazur.qrezzy.feature.generator.GeneratorViewModel
import software.mazur.qrezzy.feature.history.HistoryRoute
import software.mazur.qrezzy.feature.history.HistoryViewModel
import software.mazur.qrezzy.feature.history.details.HistoryDetailsViewModel
import software.mazur.qrezzy.feature.home.HomeViewModel
import software.mazur.qrezzy.feature.onboarding.OnboardingViewModel
import software.mazur.qrezzy.feature.scanner.ScannerViewModel
import software.mazur.qrezzy.feature.settings.SettingsViewModel
import software.mazur.qrezzy.feature.splash.SplashViewModel

@RunWith(AndroidJUnit4::class)
class AndroidAppGraphSmokeTest {
    @Test
    fun shouldResolveAppGraphAndInstantiateAllViewModelsIncludingSavedStateHandle() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val application = instrumentation.targetContext.applicationContext as QrezzyApplication
        val appGraph = application.appGraph

        assertNotNull(appGraph.crashReporter)
        assertNotNull(appGraph.initializeAppSettingsUseCase)
        assertNotNull(appGraph.observeAppSettingsUseCase)
        assertNotNull(appGraph.qrSharingService)

        val factory = appGraph.metroViewModelFactory
        instrumentation.runOnMainSync {
            assertNotNull(factory.create(SplashViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(OnboardingViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(HomeViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(ScannerViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(GeneratorViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(HistoryViewModel::class, CreationExtras.Empty))
            assertNotNull(factory.create(SettingsViewModel::class, CreationExtras.Empty))

            val owner = TestSavedStateOwner()
            owner.enableSavedStateHandles()
            val extras = MutableCreationExtras().apply {
                set(SAVED_STATE_REGISTRY_OWNER_KEY, owner)
                set(VIEW_MODEL_STORE_OWNER_KEY, owner)
                set(
                    DEFAULT_ARGS_KEY,
                    Bundle().apply { putLong(HistoryRoute.Details.HISTORY_ID_ARG, 42L) }
                )
            }
            val detailsViewModel = ViewModelProvider.create(
                owner = owner,
                factory = factory,
                extras = extras
            )[HistoryDetailsViewModel::class]
            assertNotNull(detailsViewModel)
        }
    }

    private class TestSavedStateOwner :
        SavedStateRegistryOwner,
        ViewModelStoreOwner {
        private val lifecycleRegistry = androidx.lifecycle.LifecycleRegistry(this)
        private val controller = SavedStateRegistryController.create(this)
        override val viewModelStore: ViewModelStore = ViewModelStore()
        override val lifecycle: androidx.lifecycle.Lifecycle get() = lifecycleRegistry
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

        init {
            controller.performAttach()
            controller.performRestore(null)
            lifecycleRegistry.currentState = androidx.lifecycle.Lifecycle.State.CREATED
        }
    }
}
