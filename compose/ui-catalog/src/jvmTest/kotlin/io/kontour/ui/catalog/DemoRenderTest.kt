package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.kontour.ui.demo.ComponentDemo
import io.kontour.ui.demo.Knob
import io.kontour.ui.demo.componentDemos
import io.kontour.ui.demo.DemoContentForTest
import io.kontour.ui.adaptive.WindowSizeClassProvider
import io.kontour.ui.foundation.Surface
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.theme.KontourTheme
import io.kontour.ui.theme.Theme
import org.jetbrains.skia.EncodedImageFormat
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.fail
import org.junit.experimental.categories.Category

/**
 * Every demo draws something, at a phone's width and at a desktop's.
 *
 * The demos are what a reader presses, and unlike `componentRegistry` they are
 * hand-written — which means they can be wrong in ways a list of specimens
 * cannot. A demo that throws, or that renders an empty card because its state
 * was seeded into a state that draws nothing, is invisible to the compiler and
 * invisible to `check-components.py`, which only counts them.
 *
 * ### Not goldens
 *
 * Deliberately. `ComponentRenderTest` already keeps 148 committed images of
 * these same components, and a second set that moved every time somebody
 * improved a demo would be reviewed by rubber stamp within a month. What is
 * asserted is the thing that is never intentional: ink on the canvas.
 *
 * ### Both widths
 *
 * 390dp because that is where a component that assumed a desktop stops fitting;
 * 1440dp because that is where its page has the controls beside it, a branch
 * that would otherwise never run in a test.
 */
@Category(Slow::class)
class DemoRenderTest {

    @Test
    fun `every demo draws at both widths`() {
        val failures = mutableListOf<String>()

        for (demo in componentDemos.values.sortedBy { it.slug }) {
            for (width in listOf(390, 1440)) {
                val result = runCatching { drewInk(demo, width) }
                result.onFailure {
                    failures += "${demo.slug} at ${width}dp threw ${it::class.simpleName}: ${it.message}"
                }
                result.onSuccess { ink ->
                    if (!ink) failures += "${demo.slug} at ${width}dp drew nothing"
                }
            }
        }

        if (failures.isNotEmpty()) {
            fail("${failures.size} demo renders failed:\n\n" + failures.joinToString("\n"))
        }
    }

    /**
     * Every setting of every knob draws something too.
     *
     * A `Choice` taken from an enum's `entries` grows by itself when somebody
     * adds a variant, which is the point — but it also means a new variant
     * arrives in the demo untested. This is what notices a variant that draws
     * nothing, and it costs one render each.
     *
     * The settings of one knob are compared with each other as well: a control
     * that every setting of draws the same picture is a dead one, unless
     * [SeenInUse] says when it shows.
     */
    @Test
    fun `every knob setting draws`() {
        val failures = mutableListOf<String>()

        for (demo in componentDemos.values.sortedBy { it.slug }) {
            for (knob in demo.knobs) {
                val pictures = mutableSetOf<Int>()
                for (setting in knob.settings) {
                    val result = runCatching { drewInk(demo, 1440, knob to setting, pictures) }
                    val where = "${demo.slug} with ${knob.label}=$setting"
                    result.onFailure {
                        failures += "$where threw ${it::class.simpleName}: ${it.message}"
                    }
                    result.onSuccess { ink -> if (!ink) failures += "$where drew nothing" }
                }
                val control = "${demo.slug}/${knob.label}"
                if (pictures.size == 1 && control !in SeenInUse) {
                    failures += "$control changes nothing: every setting draws the same picture"
                }
                if (pictures.size > 1 && control in SeenInUse) {
                    failures += "$control does change the picture, so it needs no reason in `SeenInUse`"
                }
            }
        }

        if (failures.isNotEmpty()) {
            fail("${failures.size} knob settings failed:\n\n" + failures.joinToString("\n"))
        }
    }

    /** Renders [demo] at [width] dp, optionally forcing one knob, and reports whether ink landed. */
    private fun drewInk(
        demo: ComponentDemo,
        width: Int,
        forced: Pair<Knob<*>, Any?>? = null,
        pictures: MutableSet<Int> = mutableSetOf(),
    ): Boolean {
        var uniform = true
        ImageComposeScene(
            width = width,
            height = 700,
            density = Density(1f),
            content = {
                KontourTheme {
                    // Both providers are load-bearing rather than ceremony.
                    //
                    // `WindowSizeClassProvider`: the adaptive components ask the
                    // width class what to be, and the default with no provider
                    // is Compact, so without this the 1440 pass would quietly
                    // draw the 390 one again.
                    //
                    // `OverlayHost`: `SplitButton`, `FabMenu` and every sheet
                    // open into one.
                    WindowSizeClassProvider(Modifier.fillMaxWidth()) {
                        OverlayHost(Modifier.fillMaxWidth()) {
                            Surface(Modifier.fillMaxWidth(), containerColour = Theme.colours.background) {
                                Box(Modifier.padding(16.dp)) {
                                    DemoContentForTest(demo, listOfNotNull(forced).toMap())
                                }
                            }
                        }
                    }
                }
            },
        ).use { scene ->
            scene.render(0L)
            // Two seconds on, when whatever draws itself in has done so.
            val bytes = requireNotNull(scene.render(2_000_000_000L).encodeToData(EncodedImageFormat.PNG)) {
                "Skia failed to encode ${demo.slug}"
            }.bytes
            pictures += bytes.contentHashCode()
            val image = ImageIO.read(ByteArrayInputStream(bytes)) ?: return false
            val first = image.getRGB(0, 0)
            outer@ for (x in 0 until image.width step 5) {
                for (y in 0 until image.height step 5) {
                    if (image.getRGB(x, y) != first) {
                        uniform = false
                        break@outer
                    }
                }
            }
        }
        return !uniform
    }

    private inline fun <T> ImageComposeScene.use(block: (ImageComposeScene) -> T): T =
        try {
            block(this)
        } finally {
            close()
        }

    private companion object {
        /** Controls that change nothing in a still picture of the example as it starts, and where they show. */
        val SeenInUse = mapOf<String, String>(
        )
    }
}
