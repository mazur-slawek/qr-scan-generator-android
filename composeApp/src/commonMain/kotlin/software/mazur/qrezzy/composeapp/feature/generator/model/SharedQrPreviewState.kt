package software.mazur.qrezzy.composeapp.feature.generator.model

import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage

sealed interface SharedQrPreviewState {
    data object Idle : SharedQrPreviewState

    data class Generating(val staleImage: SharedQrRenderedImage? = null) : SharedQrPreviewState

    data class Ready(val image: SharedQrRenderedImage) : SharedQrPreviewState

    data class Error(val error: SharedQrGenerationError) : SharedQrPreviewState
}

internal fun SharedQrPreviewState.toPendingState(content: String): SharedQrPreviewState {
    if (content.isBlank()) return SharedQrPreviewState.Idle

    val staleImage = when (this) {
        is SharedQrPreviewState.Ready -> image
        is SharedQrPreviewState.Generating -> staleImage
        SharedQrPreviewState.Idle, is SharedQrPreviewState.Error -> null
    }
    return SharedQrPreviewState.Generating(staleImage = staleImage)
}
