package ai.antigem.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import ai.antigem.R

/**
 * The Kernex launcher icon: when [showBackground] is true, draws both the gradient launcher backing and
 * the twin-sparkle foreground; when false, draws only the background-removed transparent foreground artwork.
 */
@Composable
fun AppIconImage(
    contentDescription: String?,
    modifier: Modifier = Modifier,
    showBackground: Boolean = true
) {
    Box(modifier.clipToBounds()) {
        if (showBackground) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_background),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }
            )
        }
        val fgScale = if (showBackground) 1.24f else 1.18f
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { scaleX = fgScale; scaleY = fgScale }
        )
    }
}
