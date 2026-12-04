package io.kontour.ui.catalog.desktop

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.kontour.ui.catalog.Catalog
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        state = rememberWindowState(width = 1280.dp, height = 900.dp),
        title = "Kontour UI Catalog",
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

/** How long a training run lets the catalog run: its first page laid out, drawn and still. */
private const val TrainingMillis = 10_000L
