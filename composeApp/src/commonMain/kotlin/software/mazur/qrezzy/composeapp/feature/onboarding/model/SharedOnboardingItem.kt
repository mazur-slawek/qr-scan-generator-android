package software.mazur.qrezzy.composeapp.feature.onboarding.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

@Immutable
data class SharedOnboardingItem(
    val type: SharedOnboardingItemType,
    val accentColor: Color,
    val iconRes: DrawableResource,
    val titleRes: StringResource,
    val descriptionRes: StringResource
)
