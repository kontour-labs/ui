package io.kontour.ui.catalog

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import io.kontour.ui.theme.Theme

/**
 * kui's mark: three rounded shapes, one inside another.
 *
 * In kui's own violets under every theme, because it is the library's name and
 * not a control. Which three follows the ground it is on, as the two files it
 * was drawn from do: `docs/brand/kui-mark-on-light.svg` and `-on-dark.svg`.
 */
@Composable
internal fun KuiMark(modifier: Modifier = Modifier, size: Dp = 32.dp, contentDescription: String? = "kui") {
    val dark = Theme.colours.background.luminance() < 0.5f
    val mark = remember(dark) { kuiVector(MarkWidth, markPaths(dark)) }
    Image(rememberVectorPainter(mark), contentDescription, modifier.size(size))
}

/** The mark with the name beside it, whose letters were drawn for it. */
@Composable
internal fun KuiLogo(modifier: Modifier = Modifier, height: Dp = 56.dp) {
    val dark = Theme.colours.background.luminance() < 0.5f
    val ink = Theme.colours.content
    val logo = remember(dark, ink) { kuiVector(LogoWidth, markPaths(dark), letters = ink) }
    Image(rememberVectorPainter(logo), "kui", modifier.height(height).aspectRatio(LogoWidth / MarkWidth))
}

private fun markPaths(dark: Boolean): List<Pair<String, Color>> = listOf(Outer, Middle, Inner).zip(
    if (dark) listOf(Color(0xFF4A3961), Color(0xFF7C37BE), Color(0xFFE2CBFF))
    else listOf(Color(0xFFE2CBFF), Color(0xFFBB86FC), Color(0xFF7C37BE)),
)

private fun kuiVector(width: Float, paths: List<Pair<String, Color>>, letters: Color? = null): ImageVector =
    ImageVector.Builder(
        name = "kui",
        defaultWidth = (width / MarkWidth * 32).dp,
        defaultHeight = 32.dp,
        viewportWidth = width,
        viewportHeight = MarkWidth,
    ).apply {
        for ((path, colour) in paths) addPath(addPathNodes(path), fill = SolidColor(colour))
        if (letters != null) {
            addGroup(translationX = 1191.4f, translationY = 157f, scaleX = 0.894f, scaleY = 0.894f)
            addPath(addPathNodes(Letters), fill = SolidColor(letters))
            clearGroup()
        }
    }.build()

private const val MarkWidth = 896f
private const val LogoWidth = 2054f

private const val Outer = "M311 0H585C798.7 0 896 97.3 896 311V585C896 798.7 798.7 896 585 896H311C97.3 896 0 798.7 0 585V311C0 97.3 97.3 0 311 0Z"
private const val Middle = "M307.3 184H496.7C644.6 184 712 251.4 712 399.3V588.7C712 736.6 644.6 804 496.7 804H307.3C159.4 804 92 736.6 92 588.7V399.3C92 251.4 159.4 184 307.3 184Z"
private const val Inner = "M303.6 362H414.4C496.6 362 534 399.4 534 481.6V592.4C534 674.6 496.6 712 414.4 712H303.6C221.4 712 184 674.6 184 592.4V481.6C184 399.4 221.4 362 303.6 362Z"
private const val Letters = "M4 50A48 48 0 0 1 100 50V570A48 48 0 0 1 4 570ZM329.7 196.5L198.1 328.1A102 102 0 0 0 198.1 472.3L329.7 603.9A48 48 0 0 0 397.5 536.1L265.9 404.5A6 6 0 0 1 265.9 395.9L397.5 264.3A48 48 0 0 0 329.7 196.5ZM452 232V432A182 182 0 0 0 816 432V232A48 48 0 0 0 720 232V432A86 86 0 0 1 548 432V232A48 48 0 0 0 452 232ZM862 232A48 48 0 0 1 958 232V570A48 48 0 0 1 862 570ZM856 54A54 54 0 0 1 964 54A54 54 0 0 1 856 54Z"
