package io.kontour.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import io.kontour.icons.tabler.outline.Apps
import io.kontour.icons.tabler.outline.Components
import io.kontour.ui.adaptive.WindowSizeClassProvider
import io.kontour.ui.adaptive.edges
import io.kontour.ui.catalog.apps.AppTakeover
import io.kontour.ui.catalog.apps.AppsPage
import io.kontour.ui.catalog.apps.LocalAppSettings
import io.kontour.ui.catalog.apps.LocalOpenApp
import io.kontour.ui.catalog.apps.MiniApp
import io.kontour.ui.demo.theme.DemoThemeProvider
import io.kontour.ui.foundation.Text
import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.motion.ScrollDefaults
import io.kontour.ui.nav.NavigationSuiteScaffold
import io.kontour.ui.overlay.OverlayHost
import io.kontour.ui.overlay.ToastHost
import io.kontour.ui.overlay.rememberToastHostState
import io.kontour.ui.platform.platformPrefersHighContrast
import io.kontour.ui.platform.platformPrefersReducedMotion
import io.kontour.ui.sheet.ModalBottomSheet
import io.kontour.ui.sheet.SheetHeader
import io.kontour.ui.theme.Theme
import io.kontour.ui.theme.deviceInDarkTheme

/**
 * The showcase: every component on a page of its own, four small apps built
 * from them, the theme they are drawn in, and the tools to judge them with.
 *
 * Runs on all five targets from the same source. That is the point: a component
 * that looks right in a JVM golden and wrong on iOS is a component the goldens
 * cannot catch, and this is where you find out.
 *
 * ### Four places
 *
 * It was eighteen tabs in one list, which mixed four kinds of thing: component
 * families, instruments, the tokens and the apps. A component could be found
 * only by knowing which tab held it and scrolling, under a label that was a
 * file name. Now:
 *
 * | | |
 * |---|---|
 * | Components | A list to search, grouped as docs.kontour.io groups them, and a page for each |
 * | Apps | The library at work. An app takes the whole window. See [AppsPage] |
 * | Theme | The theme, and the tokens it changes |
 * | Tools | Frame rates, haptics, back, and conditions to test under |
 *
 * About is behind kui's mark, and the display settings are a button away on
 * every page, because each corresponds to a setting an app cannot refuse.
 *
 * Navigation is a [NavigationSuiteScaffold]: a bar on a phone and a rail above.
 * The lists are panes beside what they open once there is room for two.
 * Resizing the window is itself a test.
 *
 * @param open Where to start: a component's slug, for a picture or a link to one.
 */
@Composable
fun Catalog(settings: CatalogSettings = rememberCatalogSettings(), open: String? = null) {
    var settingsOpen by remember { mutableStateOf(false) }
    // The app running in place of the gallery, by name so it survives being
    // saved on every platform. See `AppTakeover`.
    var runningName by rememberSaveable { mutableStateOf<String?>(null) }
    val running = runningName?.let { name -> MiniApp.entries.firstOrNull { it.name == name } }

    val density = LocalDensity.current
    // `deviceInDarkTheme()`, not Compose's own: this app has a dark switch
    // *and* reports its appearance to the host, and on iOS those are the
    // same property. See `deviceInDarkTheme`.
    val systemDark = deviceInDarkTheme()
    val systemHighContrast = platformPrefersHighContrast()
    val systemReduceMotion = platformPrefersReducedMotion()

    CompositionLocalProvider(
        // Font scale is applied here rather than inside the theme because it is a
        // *platform* setting: the theme's type ramp is in sp, and this is what
        // makes sp mean something different. Scaling the ramp instead would look
        // similar and prove nothing.
        //
        // `hostDensity` rather than a `Density(...)` written out here, because
        // the one written out here dropped the phone's own text-size setting on
        // the floor.
        LocalDensity provides hostDensity(density, settings.textScale),
        LocalLayoutDirection provides
            if (settings.rightToLeft) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        DemoThemeProvider(
            settings = settings,
            systemDark = systemDark,
            systemHighContrast = systemHighContrast,
            systemReduceMotion = systemReduceMotion,
        ) {
            // Overriding the modality has to happen *inside* the theme, which
            // installs the tracker that would otherwise set it from real input.
            val overridden = settings.modality
            CompositionLocalProvider(
                LocalInputModality provides (overridden ?: LocalInputModality.current)
            ) {
                WindowSizeClassProvider(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize()) {
                        OverlayHost {
                            // Where a specimen with no state of its own sends its
                            // press. Remembered rather than written inline: the
                            // local is static, and a fresh lambda every
                            // recomposition would recompose the whole gallery
                            // under it.
                            val toasts = rememberToastHostState()
                            ToastHost(toasts)

                            CompositionLocalProvider(
                                LocalCatalogEcho provides remember(toasts) {
                                    { what: String -> toasts.show(what) }
                                },
                                LocalOpenApp provides remember { { app: MiniApp -> runningName = app.name } },
                                LocalAppSettings provides settings,
                            ) {
                                val gallery = rememberGalleryState(open)
                                AppTakeover(running = running, onLeave = { runningName = null }) {
                                    Gallery(gallery, settings, onSettings = { settingsOpen = true })
                                }

                                SettingsSheet(
                                    visible = settingsOpen,
                                    settings = settings,
                                    systemDark = systemDark,
                                    onDismiss = { settingsOpen = false },
                                )
                            }
                        }

                        // Outside the host on purpose. A readout drawn *inside* it
                        // would be covered by the first sheet that opened, which is
                        // precisely the moment there is something to read.
                        if (settings.frameTimes) {
                            FrameReadout(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(WindowInsets.edges.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                                    .padding(Theme.spacing.sm)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The switches, in a sheet so they are reachable on a phone.
 *
 * The list itself is `DisplaySettingsControls`, shared with the documentation
 * site's popover. It used to be spelled out here and spelled out again there,
 * which is how the two came to draw the same rows in a different order — and how
 * the font-scale defect above got into both hosts in identical words. What is
 * left here is the sheet's own shape: a header, and the spacing a sheet wants
 * rather than the tighter spacing a popover wants.
 *
 * **It scrolls.** It has to: measured, this panel is 728dp at 100% type and
 * 863dp at 200%, against roughly 867dp of usable window on a Pixel-class device
 * and 640dp on a 5" one. It used to be cropped instead — the sheet measured its
 * content unbounded — and at 200% a reader lost Text size and Input modality,
 * the two controls they had opened the panel to reach.
 * `SettingsPanelHeightTest` still holds those numbers as a ceiling, now as a
 * ratchet on how long the panel is rather than on how much of it survives.
 */
@Composable
internal fun SettingsSheet(
    visible: Boolean,
    settings: CatalogSettings,
    systemDark: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(visible = visible, onDismissRequest = onDismiss) { padding ->
        SettingsSheetContent(settings, systemDark, padding)
    }
}

/**
 * The sheet's column, without the sheet — so a test can photograph and measure it.
 *
 * Scrolls, because the panel is taller than a phone. The sheet measures its
 * content at the room it has, which is what gives this `verticalScroll` a finite
 * viewport to scroll within. That order matters: measured unbounded, as the
 * sheet once did, Compose refuses a scroller outright and throws — so this line
 * and the `:ui` change are one change, not two.
 *
 * Outside a sheet — the popover on a wide window uses the same controls through
 * [DisplaySettingsControls] — there is room, and this is not the composable
 * being used.
 */
@Composable
internal fun SettingsSheetContent(
    settings: CatalogSettings,
    systemDark: Boolean,
    safeArea: PaddingValues = PaddingValues(),
) {
    Column(
        Modifier
            .pageScroll(flingBehavior = ScrollDefaults.flingBehavior(), barPadding = PaddingValues(bottom = safeArea.calculateBottomPadding()))
            // **Inside the scroller, which is the whole point of being handed
            // it.** Outside it — which is what the sheet used to do for every
            // caller — the viewport stops above the gesture bar and the last
            // control comes to rest short of it. Inside, the panel scrolls
            // *through* the bar and the last control clears it. At 200% type
            // this panel is 863dp against about 867 of window, so the last
            // control is one a reader at that size opened the panel for.
            .padding(bottom = safeArea.calculateBottomPadding()),
    ) {
        // Full width and unpadded: the header keeps the sheet's inset round
        // itself, under the handle and at its start. Padded here as well, it
        // sat 8dp below the handle's band and its title 16dp in from the
        // controls it heads.
        SheetHeader() {
            +"Display settings"
        }
        Column(
            Modifier.padding(start = Theme.spacing.md, end = Theme.spacing.md, bottom = Theme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm),
        ) {
            DisplaySettingsControls(settings, systemDark)
        }
    }
}

