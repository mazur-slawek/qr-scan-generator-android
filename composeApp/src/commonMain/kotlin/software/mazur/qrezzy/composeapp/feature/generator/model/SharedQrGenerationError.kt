package software.mazur.qrezzy.composeapp.feature.generator.model

sealed interface SharedQrGenerationError {
    data object CannotEncode : SharedQrGenerationError

    data object Unknown : SharedQrGenerationError
}
