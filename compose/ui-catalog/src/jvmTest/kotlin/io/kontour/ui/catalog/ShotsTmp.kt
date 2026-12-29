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

    @Test
    fun sheets() {
        val out = File(System.getenv("SHOTS_OUT") ?: return).apply { mkdirs() }
        val only = System.getenv("SHOTS_ONLY")?.split(",")
        val slugs = only ?: demoFamilies.flatMap { it.demos.map { d -> d.slug } }
        for ((kind, w, h, across, per, dark) in listOf(Kind("phone", 390, 780, 6, 6, false), Kind("wide", 1000, 760, 2, 4, true))) {
            slugs.chunked(per).forEachIndexed { i, chunk ->
                val sheet = java.awt.image.BufferedImage(w * across + 10 * across, (h + 10) * ((chunk.size + across - 1) / across), 1)
                val g = sheet.createGraphics()
                chunk.forEachIndexed { j, slug ->
                    runCatching {
                        Scene(width = w, height = h, density = 1f) {
                            Catalog(CatalogSettings().apply { this.dark = dark; highContrast = false; reduceMotion = true }, open = slug)
                        }.use { s -> g.drawImage(s.frames(30), (j % across) * (w + 10), (j / across) * (h + 10), null) }
                    }.onFailure { println("SHOT $slug failed: $it"); it.printStackTrace() }
                }
                ImageIO.write(sheet, "png", File(out, "sheet-$kind-%02d.png".format(i)))
            }
        }
        File(out, "slugs.txt").writeText(slugs.joinToString("\n"))
    }
    private data class Kind(val n: String, val w: Int, val h: Int, val across: Int, val per: Int, val dark: Boolean)
}
