package software.mazur.qrezzy.domain.settings.usecase

import dev.zacsweers.metro.Inject

@Inject
class CanSaveQrUseCase(private val getHistoryLimitStatusUseCase: GetHistoryLimitStatusUseCase) {
    suspend operator fun invoke(): Boolean = !getHistoryLimitStatusUseCase().isLimitReached
}
