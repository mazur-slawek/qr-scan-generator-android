package software.mazur.qrezzy.feature.home

import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@ContributesIntoMap(AppScope::class)
@ViewModelKey
@Inject
class HomeViewModel : ViewModel() {
    private val _selectedTab = MutableStateFlow(HomeTab.SCAN)
    val selectedTab = _selectedTab.asStateFlow()

    fun onTabSelected(tab: HomeTab) {
        _selectedTab.value = tab
    }
}
