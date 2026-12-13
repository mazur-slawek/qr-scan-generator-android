package software.mazur.qrezzy.composeapp.components.qr

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import software.mazur.brutalkit.BrutalAnimatedStars
import software.mazur.brutalkit.BrutalSpacing
import software.mazur.qrezzy.composeapp.resources.QrezzyRes
import software.mazur.qrezzy.composeapp.resources.accessibility_qr_preview

@Composable
fun SharedQrPreview(imageBitmap: ImageBitmap?, modifier: Modifier = Modifier) {
    val latestBitmap by rememberUpdatedState(imageBitmap)
    val contentDescription = stringResource(QrezzyRes.string.accessibility_qr_preview)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                top = SharedQrPreviewDefaults.Container.topPadding,
                bottom = SharedQrPreviewDefaults.Container.bottomPadding
            )
            .height(SharedQrPreviewDefaults.Container.height),
        shape = ShapeDefaults.Medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = SharedQrPreviewDefaults.Container.elevation)
    ) {
        BrutalAnimatedStars(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(SharedQrPreviewDefaults.Container.contentPadding),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = latestBitmap != null,
                    enter = fadeIn(animationSpec = tween(SharedQrPreviewDefaults.Animation.FADE_IN_DURATION_MILLIS)),
                    exit = fadeOut(animationSpec = tween(SharedQrPreviewDefaults.Animation.FADE_OUT_DURATION_MILLIS)),
                    label = "shared_qr_preview_visibility_animation"
                ) {
                    latestBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

private object SharedQrPreviewDefaults {
    object Container {
        val height = 220.dp
        val elevation = 2.dp
        val topPadding = BrutalSpacing.Space16
        val bottomPadding = BrutalSpacing.Space2
        val contentPadding = BrutalSpacing.Space12
    }

    object Animation {
        const val FADE_IN_DURATION_MILLIS = 250
        const val FADE_OUT_DURATION_MILLIS = 200
    }
}
