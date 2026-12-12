package software.mazur.qrezzy.domain.qr.usecase

import dev.zacsweers.metro.Inject
import software.mazur.qrezzy.domain.qr.model.HistorySummary
import software.mazur.qrezzy.domain.qr.repository.QrRepository

@Inject
class GetHistorySummaryUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(): HistorySummary =
        HistorySummary(itemsCount = repository.getCount(), latestCreatedAt = repository.getLatestCreatedAt())
}
