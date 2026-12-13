package software.mazur.qrezzy.composeapp.platform

import androidx.compose.ui.graphics.ImageBitmap
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

const val DEFAULT_QR_RENDER_SIZE_PX = 512

class SharedQrRenderedImage(val imageBitmap: ImageBitmap? = null, val platformPayload: Any? = null)

interface SharedQrRenderer {
    suspend fun render(content: String, style: QrStyle, sizePx: Int = DEFAULT_QR_RENDER_SIZE_PX): SharedQrRenderedImage?
}

interface SharedQrActions {
    suspend fun shareQr(image: SharedQrRenderedImage, fileName: String): Boolean

    suspend fun saveQr(image: SharedQrRenderedImage, fileName: String): Boolean
}

interface SharedFeedbackNotifier {
    fun showMessage(message: String)
}

interface SharedErrorReporter {
    fun log(message: String)

    fun recordException(throwable: Throwable)
}

object NoOpSharedErrorReporter : SharedErrorReporter {
    override fun log(message: String) = Unit

    override fun recordException(throwable: Throwable) = Unit
}
