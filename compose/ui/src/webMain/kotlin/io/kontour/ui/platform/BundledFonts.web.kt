package io.kontour.ui.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import io.kontour.ui.generated.resources.Res
import io.kontour.ui.generated.resources.jetbrains_mono_bold
import io.kontour.ui.generated.resources.jetbrains_mono_regular
import io.kontour.ui.generated.resources.outfit_bold
import io.kontour.ui.generated.resources.outfit_extrabold
import io.kontour.ui.generated.resources.outfit_medium
import io.kontour.ui.generated.resources.outfit_regular
import io.kontour.ui.generated.resources.outfit_semibold
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont

/**
 * All seven, through Compose Resources' own `preloadFont`, which is null until
 * the face is in. It fills the same cache `Font` reads, so the type scale's
 * families, asked for in the same frame, have the real faces by the time this
 * says yes.
 *
 * About 350 KB on a first visit, which every app on the library downloads
 * anyway: the type scale and every text field draw with them. On a visit with
 * the browser's `compose_web_resources_cache` warm it is a frame or two.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal actual fun rememberBundledFontsReady(): Boolean {
    val regular = preloadFont(Res.font.outfit_regular, FontWeight.Normal)
    val medium = preloadFont(Res.font.outfit_medium, FontWeight.Medium)
    val semiBold = preloadFont(Res.font.outfit_semibold, FontWeight.SemiBold)
    val bold = preloadFont(Res.font.outfit_bold, FontWeight.Bold)
    val extraBold = preloadFont(Res.font.outfit_extrabold, FontWeight.ExtraBold)
    val monoRegular = preloadFont(Res.font.jetbrains_mono_regular, FontWeight.Normal)
    val monoBold = preloadFont(Res.font.jetbrains_mono_bold, FontWeight.Bold)
    return regular.value != null && medium.value != null && semiBold.value != null &&
        bold.value != null && extraBold.value != null && monoRegular.value != null && monoBold.value != null
}
