package software.mazur.qrezzy.domain.settings.usecase

class CanSaveQrUseCase(private val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase) {
    suspend operator fun invoke(): Boolean = !getHistoryLimitStatusUseCase().isLimitReached
}
