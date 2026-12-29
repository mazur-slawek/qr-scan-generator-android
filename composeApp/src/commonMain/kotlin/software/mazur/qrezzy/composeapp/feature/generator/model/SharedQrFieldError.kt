package software.mazur.qrezzy.composeapp.feature.generator.model

sealed interface SharedQrFieldError {
    data class MaxLength(val maxLength: Int) : SharedQrFieldError
}
