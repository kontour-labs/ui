package io.kontour.ui.catalog

import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import io.kontour.ui.demo.*
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

class ShotsTmp {
    @Test
    fun shots() {
        val out = File(System.getenv("SHOTS_OUT") ?: return).apply { mkdirs() }
        // name|slug or place|width|height|dark
        for (line in File(out, "list.txt").readLines().filter { it.isNotBlank() }) {
            val (name, what, w, h, dark) = line.split("|")
            runCatching {
                Scene(width = w.toInt() * 2, height = h.toInt() * 2, density = 2f) {
                    Catalog(CatalogSettings().apply { this.dark = dark == "1"; highContrast = false; reduceMotion = true }, open = what.ifEmpty { null })
                }.use { s -> ImageIO.write(s.frames(40), "png", File(out, "$name.png")) }
            }.onFailure { println("SHOT $name failed: $it"); it.printStackTrace() }
        }
    }
}
