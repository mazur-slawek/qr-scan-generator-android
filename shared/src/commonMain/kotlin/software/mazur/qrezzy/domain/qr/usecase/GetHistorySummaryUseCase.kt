package software.mazur.qrezzy.domain.qr.usecase

import software.mazur.qrezzy.domain.qr.model.HistorySummary
import software.mazur.qrezzy.domain.qr.repository.QrRepository

class GetHistorySummaryUseCase(private val repository: QrRepository) {
    suspend operator fun invoke(): HistorySummary =
        HistorySummary(itemsCount = repository.getCount(), latestCreatedAt = repository.getLatestCreatedAt())
}
