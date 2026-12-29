package software.mazur.qrezzy.composeapp.feature.generator.model

sealed interface SharedGeneratorUiEvent {
    data object QrSaved : SharedGeneratorUiEvent

    data object QrSaveFailed : SharedGeneratorUiEvent
}
