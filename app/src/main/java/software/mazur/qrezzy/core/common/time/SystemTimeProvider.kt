package software.mazur.qrezzy.core.common.time

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import software.mazur.qrezzy.domain.common.TimeProvider

@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class SystemTimeProvider : TimeProvider {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
