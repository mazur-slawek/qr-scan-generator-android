package software.mazur.qrezzy.feature.history

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import software.mazur.qrezzy.composeapp.feature.history.SharedHistoryDependencies
import software.mazur.qrezzy.composeapp.platform.SharedErrorReporter
import software.mazur.qrezzy.composeapp.platform.SharedFeedbackNotifier
import software.mazur.qrezzy.composeapp.platform.SharedQrActions
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderResult
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderedImage
import software.mazur.qrezzy.composeapp.platform.SharedQrRenderer
import software.mazur.qrezzy.core.common.crash.CrashReporter
import software.mazur.qrezzy.core.common.sharing.QrSharingService
import software.mazur.qrezzy.core.qr.renderer.QrBitmapGenerator
import software.mazur.qrezzy.core.qr.renderer.QrGenerationResult
import software.mazur.qrezzy.di.AndroidAppGraph
import software.mazur.qrezzy.domain.qr.model.style.QrStyle

fun createAndroidSharedHistoryDependencies(appGraph: AndroidAppGraph, context: Context): SharedHistoryDependencies =
    SharedHistoryDependencies(
        observeQrItemsUseCase = appGraph.observeQrItemsUseCase,
        getQrByIdUseCase = appGraph.getQrByIdUseCase,
        deleteQrItemsUseCase = appGraph.deleteQrItemsUseCase,
        toggleQrFavoriteUseCase = appGraph.toggleQrFavoriteUseCase,
        updateQrStyleUseCase = appGraph.updateQrStyleUseCase,
        qrRenderer = AndroidSharedQrRenderer(
            qrBitmapGenerator = appGraph.qrBitmapGenerator,
            crashReporter = appGraph.crashReporter
        ),
        qrActions = AndroidSharedQrActions(qrSharingService = appGraph.qrSharingService),
        feedbackNotifier = AndroidSharedFeedbackNotifier(context = context.applicationContext),
        errorReporter = AndroidSharedErrorReporter(crashReporter = appGraph.crashReporter)
    )

internal class AndroidSharedQrRenderer(private val qrBitmapGenerator: QrBitmapGenerator, private val crashReporter: CrashReporter) :
    SharedQrRenderer {
    override suspend fun render(content: String, style: QrStyle, sizePx: Int): SharedQrRenderedImage? =
        when (val result = renderResult(content = content, style = style, sizePx = sizePx)) {
            is SharedQrRenderResult.Success -> result.image
            is SharedQrRenderResult.Failed -> {
                crashReporter.recordException(result.throwable)
                null
            }
            SharedQrRenderResult.Blank, SharedQrRenderResult.CannotEncode -> null
        }

    override suspend fun renderResult(content: String, style: QrStyle, sizePx: Int): SharedQrRenderResult =
        withContext(Dispatchers.Default) {
            when (val result = qrBitmapGenerator.generate(content = content, size = sizePx, style = style)) {
                null -> SharedQrRenderResult.Blank
                is QrGenerationResult.Success -> SharedQrRenderResult.Success(
                    SharedQrRenderedImage(
                        imageBitmap = result.bitmap.asImageBitmap(),
                        platformPayload = result.bitmap,
                        usedSquarePatternFallback = result.usedSquarePatternFallback
                    )
                )
                QrGenerationResult.CannotEncode -> SharedQrRenderResult.CannotEncode
                is QrGenerationResult.Failed -> SharedQrRenderResult.Failed(result.throwable)
            }
        }
}

private class AndroidSharedQrActions(private val qrSharingService: QrSharingService) : SharedQrActions {
    override suspend fun shareQr(image: SharedQrRenderedImage, fileName: String): Boolean {
        val bitmap = image.platformPayload as? Bitmap ?: return false
        return withContext(Dispatchers.IO) {
            qrSharingService.shareBitmap(bitmap = bitmap, fileName = fileName)
            true
        }
    }

    override suspend fun saveQr(image: SharedQrRenderedImage, fileName: String): Boolean {
        val bitmap = image.platformPayload as? Bitmap ?: return false
        return withContext(Dispatchers.IO) {
            qrSharingService.saveBitmap(bitmap = bitmap, fileName = fileName)
        }
    }
}

internal class AndroidSharedFeedbackNotifier(private val context: Context) : SharedFeedbackNotifier {
    override fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

internal class AndroidSharedErrorReporter(private val crashReporter: CrashReporter) : SharedErrorReporter {
    override fun log(message: String) {
        crashReporter.log(message)
    }

    override fun recordException(throwable: Throwable) {
        crashReporter.recordException(throwable)
    }
}
