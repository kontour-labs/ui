package io.kontour.ui.catalog.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.kontour.ui.catalog.Catalog
import kotlinx.coroutines.delay
import java.awt.Taskbar
import java.awt.image.BufferedImage
import java.time.Duration
import java.time.Instant
import javax.imageio.ImageIO

fun main() = application {
    val icon = remember { kuiIcon() }
    Window(
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1280.dp, height = 900.dp),
        title = "kui",
        icon = remember { BitmapPainter(icon.toComposeImageBitmap()) },
    ) {
        Catalog()
        // A packaging's training run, for the ahead-of-time cache: the
        // catalog's first page drawn and settled, and then out. Set by the
        // Compose plugin while it packages a build with `aot {}`.
        if (System.getProperty("compose.aot.training-run") == "true") {
            LaunchedEffect(Unit) {
                delay(TrainingMillis)
                exitApplication()
            }
        }
        // How long the catalog took to draw, from the process starting, for
        // timing a packaging against another: printed, and out.
        if (System.getenv("KONTOUR_STARTUP_PROBE") != null) {
            LaunchedEffect(Unit) {
                withFrameNanos { }
                withFrameNanos { }
                val started = ProcessHandle.current().info().startInstant().orElse(null)
                if (started != null) println("STARTUP ${Duration.between(started, Instant.now()).toMillis()}ms")
                exitApplication()
            }
        }
    }
}

/**
 * The mark, for the window and, on a Mac, the Dock.
 *
 * A Mac takes its Dock icon from the app's bundle and pays the window's no
 * attention, and `./gradlew run` has no bundle: it showed Java's own.
 */
private fun kuiIcon(): BufferedImage {
    val icon = ImageIO.read(object {}.javaClass.getResource("/kui.png"))
    if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
        Taskbar.getTaskbar().iconImage = icon
    }
    return icon
}

/** How long a training run lets the catalog run: its first page laid out, drawn and still. */
private const val TrainingMillis = 10_000L
