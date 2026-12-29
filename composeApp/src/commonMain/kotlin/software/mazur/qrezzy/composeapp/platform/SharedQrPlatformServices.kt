package software.mazur.qrezzy.composeapp.platform

import androidx.compose.ui.graphics.ImageBitmap
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

const val DEFAULT_QR_RENDER_SIZE_PX = 512

class SharedQrRenderedImage(
    val imageBitmap: ImageBitmap? = null,
    val platformPayload: Any? = null,
    val usedSquarePatternFallback: Boolean = false
)

sealed interface SharedQrRenderResult {
    data object Blank : SharedQrRenderResult

    data class Success(val image: SharedQrRenderedImage) : SharedQrRenderResult

    data object CannotEncode : SharedQrRenderResult

    data class Failed(val throwable: Throwable) : SharedQrRenderResult
}

interface SharedQrRenderer {
    suspend fun render(content: String, style: QrStyle, sizePx: Int = DEFAULT_QR_RENDER_SIZE_PX): SharedQrRenderedImage?

    suspend fun renderResult(content: String, style: QrStyle, sizePx: Int = DEFAULT_QR_RENDER_SIZE_PX): SharedQrRenderResult {
        if (content.isBlank()) return SharedQrRenderResult.Blank
        val image = render(content = content, style = style, sizePx = sizePx)
        return if (image != null) SharedQrRenderResult.Success(image) else SharedQrRenderResult.CannotEncode
    }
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
