package io.kontour.ui.theme

import io.kontour.ui.foundation.TrackedOverscrollFactory
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.intl.Locale
import io.kontour.ui.adaptive.LocalWindowSizeClass
import io.kontour.ui.adaptive.PhoneDefault
import io.kontour.ui.adaptive.rememberWindowSizeClassFromWindow
import io.kontour.ui.foundation.SystemIcons
import io.kontour.ui.foundation.LocalContentColour
import io.kontour.ui.foundation.LocalTextStyle
import io.kontour.ui.foundation.textSelectionColours
import io.kontour.ui.input.LocalInputModality
import io.kontour.ui.input.LocalInputModalityState
import io.kontour.ui.input.rememberInputModalityState
import io.kontour.ui.input.trackInputModality
import io.kontour.ui.interaction.FeedbackDispatcher
import io.kontour.ui.interaction.HapticsLevel
import io.kontour.ui.interaction.LocalHapticsLevel
import io.kontour.ui.interaction.HoverWatch
import io.kontour.ui.interaction.LocalHoverWatch
import io.kontour.ui.interaction.watchHover
import io.kontour.ui.interaction.FeedbackFloor
import io.kontour.ui.interaction.LocalFeedbackFloor
import io.kontour.ui.interaction.LocalFeedback
import io.kontour.ui.interaction.rememberDefaultFeedbackDispatcher
import io.kontour.ui.locale.LocaleFormats
import io.kontour.ui.locale.ScriptTypography
import io.kontour.ui.locale.forLocale
import io.kontour.ui.locale.layoutDirection
import io.kontour.ui.locale.platformLocale
import io.kontour.ui.locale.rememberLocaleFormats
import io.kontour.ui.motion.FingerTrail
import io.kontour.ui.motion.catchRestedFlicks
import io.kontour.ui.overlay.EscapeNeverGoesBack
import io.kontour.ui.platform.platformLosesRestedFlicks
import io.kontour.ui.platform.platformGuardsHomeIndicator
import io.kontour.ui.platform.browserTakesUnclaimedTouchMoves
import io.kontour.ui.platform.LocalBundledFontsReadyOverride
import io.kontour.ui.platform.rememberBundledFontsReady
import io.kontour.ui.interaction.keepsHeldTouches
import io.kontour.ui.input.guardHomeIndicator
import io.kontour.ui.platform.platformPrefersHighContrast
import io.kontour.ui.platform.platformPrefersReducedMotion
import io.kontour.ui.platform.InstallKeyboardPrimer
import io.kontour.ui.platform.platformReportAppearance
import io.kontour.ui.platform.platformSystemDark

/**
 * The design system's tokens, for reading inside a composable.
 *
 * ```
 * Box(
 *     Modifier
 *         .background(Theme.colours.surface, Theme.shapes.medium)
 *         .padding(Theme.spacing.md)
 * ) {
 *     Text("Departures", style = Theme.typography.titleMedium)
 * }
 * ```
 *
 * Every component reads through here. A component that hardcodes a colour, a
 * radius or a duration cannot be re-themed, cannot respond to the contrast
 * setting, and will not honour reduced motion — so it fails review, and the
 * component contract test that ships alongside it.
 */
object Theme {
    /**
     * The scheme in effect, which during a cross-fade is not the one the local
     * carries.
     *
     * See [ThemeFadeState]. The static local holds the fade's **target** so that
     * providing it costs one whole-subtree invalidation per theme change rather
     * than one per frame; the frames in between come off a handle whose identity
     * does not move, and reading them here is a snapshot read, so a composable
     * that reads a colour recomposes and one that does not is left alone.
     *
     * The handle applies only while the value the local carries is the same
     * object it was installed against. Anything else — `ProvideTokens`, or a
     * caller providing `LocalColourScheme` directly — was set closer and wins.
     */
    val colours: ColourScheme
        @Composable @ReadOnlyComposable get() {
            val provided = LocalColourScheme.current
            val fading = LocalThemeFade.current
            return if (fading != null && fading.targetColours === provided) {
                fading.fade.colours
            } else {
                provided
            }
        }

    val typography: Typography
        @Composable @ReadOnlyComposable get() = LocalTypography.current

    val shapes: Shapes
        @Composable @ReadOnlyComposable get() = LocalShapes.current

    val spacing: Spacing
        @Composable @ReadOnlyComposable get() = LocalSpacing.current

    /** @see colours — the elevation scale travels with the scheme and resolves the same way. */
    val elevation: Elevation
        @Composable @ReadOnlyComposable get() {
            val provided = LocalElevation.current
            val fading = LocalThemeFade.current
            return if (fading != null && fading.targetElevation === provided) {
                fading.fade.elevation
            } else {
                provided
            }
        }

    val motion: Motion
        @Composable @ReadOnlyComposable get() = LocalMotion.current

    val sizing: Sizing
        @Composable @ReadOnlyComposable get() = LocalSizing.current

    /**
     * The geometry a brand adjusts. See [ComponentDefaults] for what earns a
     * field there and what belongs in one of the families above instead.
     */
    val componentDefaults: ComponentDefaults
        @Composable @ReadOnlyComposable get() = LocalComponentDefaults.current

    /**
     * Every word the library puts on screen that the caller did not supply.
     *
     * Read by parameter defaults rather than at the point of use, so a call site
     * can still override one without going through the theme.
     */
    val strings: Strings
        @Composable @ReadOnlyComposable get() = LocalStrings.current

    /**
     * Every glyph the library draws that the caller did not supply: a select's
     * chevron, a toast's close, a sorted column's arrow. Tabler's unless the app
     * gives `KontourTheme` a set of its own; see [SystemIcons].
     *
     * Read by parameter defaults where a component takes the glyph, as
     * [strings] is, so a call site can still override one.
     */
    val icons: SystemIcons
        @Composable @ReadOnlyComposable get() = LocalSystemIcons.current

    /**
     * How this reader writes everything that is not words: numbers, dates,
     * times, lists and plurals. See [LocaleFormats].
     *
     * Built for [locale] by `KontourTheme`, and what every component that puts
     * a number or a date on screen reads — so a caller writing their own should
     * read it too, and a German reader gets `1.234` from both.
     */
    val formats: LocaleFormats
        @Composable @ReadOnlyComposable get() = LocalLocaleFormats.current

    /** The locale [formats] is written for. */
    val locale: Locale
        @Composable @ReadOnlyComposable get() = LocalLocaleFormats.current.locale
}

/**
 * Whether the **device** is set to dark, which is not `isSystemInDarkTheme()`.
 *
 * Public because the difference is a trap for any application that offers a dark
 * switch of its own, and this library makes that trap: [KontourTheme] tells the
 * host what appearance it is drawing, and on iOS the only property that says so
 * is also the one Compose Multiplatform reads its system theme back out of. An
 * app that reports dark and then asks `isSystemInDarkTheme()` what the device is
 * set to gets `true`, whatever the phone says.
 *
 * So an application with a **"follow the device" setting** should resolve it
 * through this and not through Compose's own. An application that simply follows
 * the system and has no switch can use either; there is no override installed to
 * read back.
 *
 * `io.kontour.ui.platform.platformSystemDark` has the mechanism and the reason
 * per platform.
 */
@Composable
fun deviceInDarkTheme(): Boolean = platformSystemDark()

/**
 * Installs the design system.
 *
 * Wrap the whole app in this once, above everything else. Nothing in
 * `io.kontour.ui` works outside it — the composition locals below fail loudly
 * rather than falling back to a default theme, because a component silently
 * rendering in the wrong palette is a worse bug than one that refuses to render.
 *
 * ```
 * KontourTheme {
 *     AppRoot()
 * }
 * ```
 *
 * Every token group is a parameter, so a screen or a product can override one
 * without forking the rest — [Theming](https://docs.kontour.io/ui/compose/theming) has the
 * recipes.
 *
 * [darkTheme], [contrast] and [reduceMotion] default to what the operating
 * system reports and follow it live, so a user who turns on "Reduce Motion"
 * mid-session sees the change immediately. Pass an explicit value to let an
 * in-app setting win.
 *
 * [contrast] and [reduceMotion] are the reader's, not the screen's, so a
 * **nested** theme inherits them from the one around it rather than asking the
 * platform again. A screen that forces dark with `KontourTheme(darkTheme = true)`
 * keeps the in-app "Reduce motion" the reader turned on above it.
 *
 * It also provides
 * [LocalWindowSizeClass][io.kontour.ui.adaptive.LocalWindowSizeClass], read
 * from the window, where nothing outside it has: a rail and two panes on a wide
 * window without a `WindowSizeClassProvider`. A provider around it, or a class
 * provided outright, is kept as it is.
 *
 * @param darkTheme Whether to use the dark scheme. Follows the system by default.
 * @param contrast Which contrast tier to render at. Follows the enclosing theme,
 *   or the system at the root.
 * @param reduceMotion Whether to damp animation. Follows the enclosing theme, or
 *   the system at the root. It wins over a custom [motion]'s own
 *   `reduceMotion`, which is set to match.
 * @param backdropBlur Whether a modal blurs the content behind it as well as
 *   dimming it. On by default. Turning it off costs the app a texture and
 *   nothing else — the shapes, the scrim, the motion and the layout are the same
 *   either way — so it is a performance dial rather than a design choice.
 *
 *   What it is worth, measured. A side sheet opening in Chromium on a software
 *   rasteriser, frame times over the animation:
 *
 *   ```
 *   blur on    p95 250-267ms, 35 frames delivered in 1.5s
 *   blur off   p95 100-117ms, 46-50 frames delivered
 *   ```
 *
 *   So on a machine with no GPU it is roughly a third of the frames and double
 *   the worst ones. On a machine with one it is a shader pass and will cost far
 *   less — which is exactly why this stays on by default and why the honest
 *   advice is to measure your own target rather than take either number.
 *   `docs/checks/measure-web.mjs` is the instrument, and it takes a `--click`.
 */
@Composable
fun KontourTheme(
    darkTheme: Boolean = deviceInDarkTheme(),
    contrast: ContrastLevel = KontourThemeDefaults.contrast(),
    reduceMotion: Boolean = KontourThemeDefaults.reduceMotion(),
    backdropBlur: Boolean = true,
    /**
     * Whether a change of scheme cross-fades rather than cutting.
     *
     * **Off**, and this reverses the decision twice over, so it is worth the
     * paragraph. It was off, then on — *"the alternative to a half-animated swap
     * is not a clean cut, it is every colour on screen changing between two
     * frames, which on a device reads as a glitch"* — and it is off again now,
     * on the report that switching dark mode is *"ridiculously laggy"* on
     * Android and on the reader's own verdict once they had seen both:
     * *"it's already not visible on iOS, and I think it looks fine."*
     *
     * The cost is what makes that verdict easy to act on. Measured by
     * `ThemeFadeCostDiagnostic` at twenty cards: a resting frame is 5.83ms and a
     * fading one 20.52, and with no shadows at all the same pair is 1.54 and
     * 9.53 — so more than half of a fading frame is blurred silhouettes being
     * re-rasterised for a change nobody was looking at. Sixteen of those frames
     * is what a switch used to cost, and `FirstThemeSwitchCostDiagnostic` puts
     * the first one at 805ms of frame time against 298 by the fourth.
     *
     * Nothing about the mechanism is deleted, because a scheme driven by
     * something an app animates itself may well want it: pass `true` and the
     * fade is exactly what it was. What it costs then is a frame's work for
     * every composable that reads a colour, for the fade's duration — see
     * `animatedTheme`. It used to cost the whole application recomposing once
     * per frame, because the scheme fed a static composition local directly; it
     * feeds that local the fade's *target* now and the frames go through a
     * handle that tracks its readers, so the difference is between "everything,
     * a dozen times" and "the things that are changing colour".
     */
    animateThemeChanges: Boolean = false,
    colours: ColourScheme = remember(darkTheme, contrast) { kontourColourScheme(darkTheme, contrast) },
    /** The type scale, in the bundled typefaces unless given. */
    typography: Typography = rememberDefaultTypography(),
    /** How round everything is. */
    shapes: Shapes = remember { Shapes() },
    /** The gaps between things. */
    spacing: Spacing = remember { Spacing() },
    /**
     * Keyed off the *scheme*, not off [darkTheme].
     *
     * The two agree for every caller who lets [colours] default, which is why
     * this went unnoticed. They come apart the moment an app supplies a palette
     * of its own: [darkTheme] picks between the built-in schemes, so an app that
     * has declined them has no reason to set it, and a dark scheme was getting
     * light-mode alphas — every card, menu and dialog flat, for a reason nothing
     * on screen explains. [ColourScheme.isDark] is already the thing `Surface`,
     * `Tag` and `Skeleton` ask when they need to know which ground they are on.
     */
    elevation: Elevation = remember(colours.isDark) { kontourElevation(colours.isDark) },
    /** How long things take to move, and how they spring. */
    motion: Motion = remember(reduceMotion) { kontourMotion(reduceMotion) },
    /** How big controls and icons are, and how thick lines are. */
    sizing: Sizing = remember(contrast) { kontourSizing(contrast) },
    /** The measurements of particular components, for a brand to adjust. */
    componentDefaults: ComponentDefaults = remember { ComponentDefaults() },
    /**
     * Every word the library says on its own. **English, whatever `locale`
     * is**: the locale changes how numbers and dates are written, and the words
     * are the app's, built from its own resources with `Strings.from` and built
     * again when its language changes. See [Other languages](https://docs.kontour.io/ui/compose/other-languages).
     */
    strings: Strings = remember { Strings() },
    /**
     * Every glyph the library draws on its own behalf. Tabler's by default;
     * `SystemIcons(close = …, chevronDown = …)` replaces the ones given and
     * keeps Tabler's for the rest.
     */
    icons: SystemIcons = SystemIcons.Default,
    /**
     * The reader's locale: the device's, followed live, at the root; the
     * enclosing theme's in a nested one.
     *
     * Pass one to run the app in a language other than the device's — an
     * in-app language setting — and [formats] follow it. A locale written in the
     * other direction from the device's sets the layout direction too, so
     * `Locale("ar")` on an English phone lays out right to left.
     */
    locale: Locale = KontourThemeDefaults.locale(),
    /**
     * How numbers, dates, times and lists are written. The platform's for
     * [locale] by default; `LocaleFormats.english()` for pictures that must not
     * change between machines; or an app's own, delegating to either.
     */
    formats: LocaleFormats = KontourThemeDefaults.formats(locale),
    /**
     * What the type scale does for [locale]'s script: faces of the app's own for
     * scripts the bundled ones do not cover, and — by default — tracking,
     * leading and italics made safe for scripts that are not Latin. See
     * [ScriptTypography].
     */
    scriptTypography: ScriptTypography = ScriptTypography(),
    /**
     * How much physical feedback the app gives. See [HapticsLevel].
     *
     * Separate from [feedback], which decides what each intent *feels like*.
     * This decides how many of them fire at all, and is the one an app is likely
     * to want to put behind a user-facing setting.
     */
    hapticsLevel: HapticsLevel = HapticsLevel.Standard,
    /** What each kind of haptic feels like. */
    feedback: FeedbackDispatcher = rememberDefaultFeedbackDispatcher(hapticsLevel),
    /** The app. */
    content: @Composable () -> Unit,
) {
    val feedbackFloor = remember { FeedbackFloor() }
    // Every style told its locale, and fitted to its script: an Arabic label
    // with Latin tracking comes apart, and a Hindi one at Latin leading loses
    // the tops of its vowel signs.
    val localisedTypography = remember(typography, locale, scriptTypography) { typography.forLocale(locale, scriptTypography) }
    // A nested KontourTheme — a screen forcing dark mode, say — re-provides the
    // token locals but must not install a second modality tracker: two Boxes
    // observing the same pointer stream is wasted work, and the inner one would
    // shadow the outer's state for part of the tree.
    val alreadyTracking = LocalInputModalityInstalled.current

    // Resolved here rather than in the parameters' defaults so it animates
    // whatever the caller passed — an app with its own scheme gets the
    // cross-fade too, not just one using the built-in light/dark pair.
    //
    // Colours and shadows go through together. They are separate tokens and it
    // would have been less code to animate the scheme alone, which is what this
    // did: the shadows then cut to their dark-mode strength on the fade's first
    // frame and waited there for the surfaces to catch up.
    // A custom motion scale is the app's *timing*; whether to damp it is the
    // reader's, and the reader said so in `reduceMotion`. A `Motion` built with
    // `kontourMotion(false)` and passed in beside `reduceMotion = true` used to
    // animate at full amplitude, because every helper reads the scale's own flag.
    val resolvedMotion = remember(motion, reduceMotion) {
        if (motion.reduceMotion == reduceMotion) motion else motion.copy(reduceMotion = reduceMotion)
    }

    val faded = if (animateThemeChanges) {
        animatedTheme(colours, elevation, resolvedMotion, contrast)
    } else {
        null
    }
    // Written before the content composes, and read by `Theme.colours` from
    // anywhere below. A plain field rather than snapshot state on purpose:
    // nothing should recompose because the *target* was re-stated, and it is
    // set on every composition of this function, which is the only place the
    // static locals below are provided from.
    faded?.targetColours = colours
    faded?.targetElevation = elevation

    // The host's chrome — Android's status and navigation bars, iOS's status
    // bar, a browser's scrollbars and address bar — takes its colours from a
    // flag nothing here had ever set, so a dark app under a light system got
    // dark icons on a dark bar. Reported from a phone.
    //
    // `colours.isDark`, not the fade's frame's: the target rather than the
    // cross-fading scheme. A status bar is light or dark with nothing in
    // between, so it flips once at the start of the fade instead of being
    // rewritten on every frame of it.
    //
    // Guarded by the same question the modality tracker asks. A nested theme —
    // a screen forcing dark over a light app — re-provides tokens for its
    // subtree and has no business repainting the window.
    if (!alreadyTracking) platformReportAppearance(colours.isDark, colours.background)

    // A browser on an iPhone opens the keyboard only for an input focused on the
    // tap itself, which Compose's text input never is: see `opensKeyboard`. Once
    // per window, so on the outermost theme alone; nothing off the web.
    if (!alreadyTracking) InstallKeyboardPrimer()

    // The window's size class wherever nothing has said one: see
    // `LocalWindowSizeClass`. Only over the untouched default, so a provider
    // outside the theme, a class provided outright and a nested theme inside
    // a measured region all keep theirs.
    val outerWindow = LocalWindowSizeClass.current
    val windowClass = if (outerWindow === PhoneDefault) rememberWindowSizeClassFromWindow() ?: outerWindow else outerWindow

    // The platform's overscroll, with an account kept of how far it has taken
    // content past an end, for a scrollbar's thumb to give way by: see
    // `TrackedOverscroll`. Wrapped once, by the outermost theme; nothing where
    // nothing overscrolls.
    val platformOverscroll = LocalOverscrollFactory.current
    val overscrollSettle = resolvedMotion.springOrTween<Float>(resolvedMotion.springDefault)
    val overscroll = remember(platformOverscroll, overscrollSettle) {
        platformOverscroll?.let { if (it is TrackedOverscrollFactory) it else TrackedOverscrollFactory(it, overscrollSettle) }
    }

    CompositionLocalProvider(
        // **The target, not the frame.** This is a static local, so providing it
        // invalidates everything below — which is right for a theme change and
        // ruinous once a fade provides a new scheme sixty times a second. The
        // frames go through `LocalThemeFade`, which never changes identity, and
        // `Theme.colours` puts the two back together.
        LocalColourScheme provides colours,
        LocalTypography provides localisedTypography,
        LocalShapes provides shapes,
        LocalSpacing provides spacing,
        LocalElevation provides elevation,
        LocalThemeFade provides faded,
        LocalMotion provides resolvedMotion,
        LocalSizing provides sizing,
        LocalComponentDefaults provides componentDefaults,
        LocalStrings provides strings,
        LocalSystemIcons provides icons,
        LocalLocaleFormats provides formats,
        LocalContrastLevel provides contrast,
        LocalBackdropBlur provides backdropBlur,
        LocalTextStyle provides localisedTypography.bodyMedium,
        // The target's, like the scheme itself: a selection is not something to
        // repaint on every frame of a fade. `TextField` draws the same pair.
        LocalTextSelectionColors provides remember(colours) { colours.textSelectionColours() },
        LocalFeedback provides feedback,
        LocalHapticsLevel provides hapticsLevel,
        // One floor per theme, so every light haptic under it shares a rate
        // limit. A floor per component is a floor per component, and a hand does
        // not feel components.
        LocalFeedbackFloor provides feedbackFloor,
        LocalWindowSizeClass provides windowClass,
        LocalOverscrollFactory provides overscroll,
    ) {
        // Only where the app has chosen a locale written the other way from the
        // device's: the platform already lays its own locale out, and an app
        // that set the direction itself — a right-to-left preview, say — keeps it.
        //
        // **Always provided, from one call site.** The content used to be called
        // from inside a direction provider where the locale needed one and from
        // outside it where it did not, and those are two places in the
        // composition: moving an in-app language between English and Arabic
        // disposed the whole application and built it again. Providing the
        // direction that is already in effect changes nothing, so it is provided
        // either way.
        val localeDirection = locale.layoutDirection
        val direction = if (localeDirection != platformLocale().layoutDirection) {
            localeDirection
        } else {
            LocalLayoutDirection.current
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            FadingContentColour(faded, colours.content) {
                ThemeContent(alreadyTracking, content)
            }
        }
    }
}

/**
 * The content colour, from the frame of a fade where there is one and from
 * [target] otherwise.
 *
 * **A scope of its own, so that the theme's is not the one that reads the fade.**
 * It was read in `KontourTheme`'s body, and a state read there recomposes all of
 * it: on every frame of a fade the theme worked out every default parameter
 * again — the type scale's fonts among them — asked the platform for its settings
 * again and compared every `remember` it holds, for one colour. Here a frame
 * recomposes this and the composables that read the colour, which are the ones
 * that are changing.
 */
@Composable
private fun FadingContentColour(fade: ThemeFadeState?, target: Color, content: @Composable () -> Unit) {
    val colour = fade?.fade?.colours?.content ?: target
    CompositionLocalProvider(LocalContentColour provides colour, content = content)
}

@Composable
private fun ThemeContent(alreadyTracking: Boolean, content: @Composable () -> Unit) {
    if (alreadyTracking) {
        content()
    } else {
        val modality = rememberInputModalityState()
        // Whether the pointer event in hand is a hover, which no haptic under
        // the theme plays for: see `HoverWatch`. Once, with the modality tracker.
        val hover = remember { HoverWatch() }
        CompositionLocalProvider(
            LocalInputModality provides modality.current,
            LocalInputModalityInstalled provides true,
            LocalInputModalityState provides modality,
            LocalHoverWatch provides hover,
        ) {
            // Once, at the outermost theme: see `catchRestedFlicks`.
            val trail = remember { FingerTrail() }
            Box(
                Modifier
                    .trackInputModality(modality)
                    .watchHover(hover)
                    .then(if (platformLosesRestedFlicks) Modifier.catchRestedFlicks(trail) else Modifier)
                    .then(if (platformGuardsHomeIndicator) Modifier.guardHomeIndicator() else Modifier)
                    .then(if (browserTakesUnclaimedTouchMoves) Modifier.keepsHeldTouches() else Modifier)
            ) {
                // Not a word until the bundled fonts are in, so the first frame
                // of text is in its own face and nothing moves when they land:
                // see `rememberBundledFontsReady`. Only the web ever waits. Once,
                // at the outermost theme: a nested one is inside this already.
                val fontsReady = LocalBundledFontsReadyOverride.current?.value ?: rememberBundledFontsReady()
                if (fontsReady) EscapeNeverGoesBack(content)
            }
        }
    }
}

/**
 * Whether an ancestor [KontourTheme] has already installed the input-modality
 * tracker. Lets nested themes re-provide tokens without duplicating the tracker,
 * and is how a nested theme knows there is a reader's choice above it to inherit.
 */
internal val LocalInputModalityInstalled = staticCompositionLocalOf { false }

/**
 * What a [KontourTheme] takes by default: the reader's settings, from the theme
 * around it or, at the root, from the platform.
 *
 * A nested theme used to read the platform again, so an app with an in-app
 * "High contrast" switch lost it the moment one screen wrapped itself in a theme
 * of its own to force dark. These are what a nested theme inherits instead, and
 * what an app passes to keep one setting while changing another.
 */
object KontourThemeDefaults {
    /** The contrast tier the enclosing [KontourTheme] chose, or the platform's at the root. */
    @Composable
    fun contrast(): ContrastLevel =
        if (LocalInputModalityInstalled.current) {
            LocalContrastLevel.current
        } else if (platformPrefersHighContrast()) {
            ContrastLevel.High
        } else {
            ContrastLevel.Standard
        }

    /** Whether the enclosing theme reduces motion, or the platform's setting at the root. */
    @Composable
    fun reduceMotion(): Boolean =
        if (LocalInputModalityInstalled.current) {
            LocalMotion.current.reduceMotion
        } else {
            platformPrefersReducedMotion()
        }

    /**
     * The enclosing theme's locale, or the device's at the root: a reader's
     * language, like their contrast, is not something a screen forcing dark mode
     * means to change.
     */
    @Composable
    fun locale(): Locale =
        if (LocalInputModalityInstalled.current) LocalLocaleFormats.current.locale else platformLocale()

    /**
     * The enclosing theme's formats when [locale] is the one they were built for —
     * an app's own formats, or the fixed English a test pins, survive a nested
     * theme — and the platform's for [locale] otherwise.
     *
     * @param locale The language and region to write for.
     */
    @Composable
    fun formats(locale: Locale): LocaleFormats {
        val enclosing = if (LocalInputModalityInstalled.current) LocalLocaleFormats.current else null
        return if (enclosing != null && enclosing.locale == locale) enclosing else rememberLocaleFormats(locale)
    }
}

private const val NOT_IN_THEME =
    "No KontourTheme found. Wrap your app in KontourTheme { … } — components " +
        "read their tokens from it and have no sensible default without one."

/**
 * The eight token families, as composition locals.
 *
 * Read them through [Theme] — `Theme.colours` is `LocalColourScheme.current` and
 * is what every component in the library uses. These are public for the other
 * direction: *providing* one for part of a tree, which [ProvideTokens] does and
 * which nothing could do from outside this module while they were `internal`.
 *
 * ### Still `staticCompositionLocalOf`, deliberately
 *
 * A static local does not track reads: changing one recomposes everything below
 * the provider rather than only the composables that read it. That sounds like
 * the wrong trade and is the right one here — a token change *is* a change to
 * everything below it, and a tracking local would pay for read bookkeeping on
 * every `Theme.spacing` in the library to avoid a recomposition that has to
 * happen anyway.
 *
 * It holds because what this carries changes **once** per theme change. A fade
 * used to provide a new scheme per frame through here, which is a dozen full-app
 * recompositions in a row and was measured on a phone as a 99.9ms peak; the
 * frames go through [LocalThemeFade] now and this carries the fade's target. See
 * `Theme.colours`, which is where a reader meets the two.
 *
 * ### They throw rather than defaulting
 *
 * Outside a [KontourTheme] there is no sensible palette, and a component drawing
 * in some fallback grey is a bug that looks like a design. The message names the
 * fix.
 */
val LocalColourScheme = staticCompositionLocalOf<ColourScheme> { error(NOT_IN_THEME) }

/**
 * The fade [LocalColourScheme] is the target of, or null when nothing is fading.
 *
 * Internal, and it stays internal: [LocalColourScheme] is public so that a
 * caller can *provide* a scheme for a subtree, and this is the mechanism by
 * which a provided one is recognised and obeyed rather than something anybody
 * needs to hand a value to. Providing the scheme is still the whole public
 * story; `Theme.colours` is where the two meet.
 *
 * Null rather than throwing, unlike every local beside it, because a theme with
 * `animateThemeChanges = false` legitimately has no fade and the absence is the
 * answer rather than a mistake.
 */
internal val LocalThemeFade = staticCompositionLocalOf<ThemeFadeState?> { null }

/** The type scale in use; read through [Theme.typography]. */
val LocalTypography = staticCompositionLocalOf<Typography> { error(NOT_IN_THEME) }

/** The corner shapes in use; read through [Theme.shapes]. */
val LocalShapes = staticCompositionLocalOf<Shapes> { error(NOT_IN_THEME) }

/** The spacing scale in use; read through [Theme.spacing]. */
val LocalSpacing = staticCompositionLocalOf<Spacing> { error(NOT_IN_THEME) }

/** The shadows in use; read through [Theme.elevation]. */
val LocalElevation = staticCompositionLocalOf<Elevation> { error(NOT_IN_THEME) }

/** The durations, easings and springs in use; read through [Theme.motion]. */
val LocalMotion = staticCompositionLocalOf<Motion> { error(NOT_IN_THEME) }

/** The shared measurements in use; read through [Theme.sizing]. */
val LocalSizing = staticCompositionLocalOf<Sizing> { error(NOT_IN_THEME) }

/** The component geometry a brand adjusts, as it is in use; read through [Theme.componentDefaults]. */
val LocalComponentDefaults = staticCompositionLocalOf<ComponentDefaults> { error(NOT_IN_THEME) }

/** The words the library says on its own, in use; read through [Theme.strings]. */
val LocalStrings = staticCompositionLocalOf<Strings> { error(NOT_IN_THEME) }

/** The glyphs the library draws on its own, in use; read through [Theme.icons]. */
val LocalSystemIcons = staticCompositionLocalOf<SystemIcons> { error(NOT_IN_THEME) }

/**
 * The formats in use; read through [Theme.formats].
 *
 * Tracking rather than static, unlike the token locals: a locale changes while
 * an app runs — the reader changes their language, or their clock — and only the
 * dates and numbers on screen need to be written again, not the whole tree.
 */
val LocalLocaleFormats = compositionLocalOf<LocaleFormats> { error(NOT_IN_THEME) }

/**
 * Change some tokens for a subtree, and **inherit the rest**.
 *
 * ```
 * ProvideTokens(colours = brandScheme) {
 *     BrandedHeader()
 * }
 * ```
 *
 * ### Why this is not `KontourTheme` nested inside itself
 *
 * A nested [KontourTheme] inherits only the reader's two settings, `contrast`
 * and `reduceMotion`. Every other parameter it is not given re-runs its
 * *default*, and those defaults build fresh tokens rather than reading the
 * enclosing theme — so
 *
 * ```
 * KontourTheme(strings = german) {
 *     KontourTheme(darkTheme = true) { … }   // ← every string is English again
 * }
 * ```
 *
 * silently reverts the strings, resets `HapticsLevel.Off` to `Standard`, and throws
 * away a custom `spacing`, `sizing` or `motion` with them. Nothing errors and
 * nothing looks wrong until somebody reads the German build. `ProvideTokens`
 * defaults every parameter to *the value already in scope*, so an argument you
 * do not pass is an argument that does not change.
 *
 * Use [KontourTheme] once, at the root. Use this for everything after it.
 *
 * ### The derived locals, which is the whole reason this is a function
 *
 * The obvious hand-rolled version —
 * `CompositionLocalProvider(LocalColourScheme provides scheme) { … }` — gets the
 * new scheme everywhere and the **old** content colour on every `Text` and
 * `Icon` in the subtree, because `LocalContentColour` is derived from the scheme
 * at the point [KontourTheme] provides it and is not re-derived by providing the
 * scheme again. Half the subtree changes. Nothing errors. The same trap sits
 * under `LocalTextStyle`, derived from `typography.bodyMedium`, and under
 * `LocalTextSelectionColors`, derived from the accent.
 *
 * So this re-provides all three — but only where they have not been *narrowed*. A
 * `Surface` sets `LocalContentColour` to the colour that reads on the ground it
 * just painted, and that ground is still painted in the outgoing palette, so its
 * narrowing is not stale and must survive. The test is equality with the
 * outgoing token: unchanged means inherited from the theme and should follow the
 * theme; anything else was set by something closer and is left alone.
 *
 * ### What it deliberately does not take
 *
 * `contrast`, `backdropBlur`, `haptics` and `feedback` are [KontourTheme]'s
 * business — they are decisions about the app, not tokens a subtree restyles —
 * and each has a public local of its own for the rare case. A subtree that wants
 * a different *contrast tier* wants a different `ColourScheme` and a different
 * `Sizing`, which are two arguments here.
 *
 * @param typography The type scale.
 * @param shapes How round everything is.
 * @param spacing The gaps between things.
 * @param elevation The shadows.
 * @param motion How long things take to move, and how they spring.
 * @param sizing How big controls and icons are, and how thick lines are.
 * @param componentDefaults The measurements of particular components.
 * @param strings The words the library says on its own.
 * @param icons The glyphs the library draws on its own.
 * @param formats How numbers, dates, times and lists are written.
 * @param content What takes the changes.
 */
@Composable
fun ProvideTokens(
    colours: ColourScheme = LocalColourScheme.current,
    typography: Typography = LocalTypography.current,
    shapes: Shapes = LocalShapes.current,
    spacing: Spacing = LocalSpacing.current,
    elevation: Elevation = LocalElevation.current,
    motion: Motion = LocalMotion.current,
    sizing: Sizing = LocalSizing.current,
    componentDefaults: ComponentDefaults = LocalComponentDefaults.current,
    strings: Strings = LocalStrings.current,
    icons: SystemIcons = LocalSystemIcons.current,
    formats: LocaleFormats = LocalLocaleFormats.current,
    content: @Composable () -> Unit,
) {
    // What is actually in effect above, which mid-fade is not what the local
    // carries — see `Theme.colours`. The test below is "was this inherited from
    // the theme", and comparing against the fade's target instead would answer
    // no on every frame of one.
    val outgoingColours = Theme.colours
    // And what will be in effect below: a caller who did not change the scheme
    // has not stopped the fade, so the ink goes on fading with it.
    val incomingColours = if (colours === LocalColourScheme.current) outgoingColours else colours
    val outgoingTypography = LocalTypography.current

    val contentColour = LocalContentColour.current
    val textStyle = LocalTextStyle.current
    // Compared with the scheme's target, which is what `KontourTheme` derived it
    // from — not the frame of a fade `outgoingColours` may be.
    val selectionColours = LocalTextSelectionColors.current
    val inheritedSelection = selectionColours == LocalColourScheme.current.textSelectionColours()

    CompositionLocalProvider(
        LocalColourScheme provides colours,
        LocalTypography provides typography,
        LocalShapes provides shapes,
        LocalSpacing provides spacing,
        LocalElevation provides elevation,
        LocalMotion provides motion,
        LocalSizing provides sizing,
        LocalComponentDefaults provides componentDefaults,
        LocalStrings provides strings,
        LocalSystemIcons provides icons,
        LocalLocaleFormats provides formats,
        LocalContentColour provides
            if (contentColour == outgoingColours.content) {
                incomingColours.content
            } else {
                contentColour
            },
        LocalTextStyle provides
            if (textStyle == outgoingTypography.bodyMedium) typography.bodyMedium else textStyle,
        LocalTextSelectionColors provides
            if (inheritedSelection) colours.textSelectionColours() else selectionColours,
        content = content,
    )
}

/**
 * The tier the current theme is rendering at. Components rarely need this —
 * the tokens have already been resolved — but a few (charts, custom drawing)
 * legitimately want to know.
 */
val LocalContrastLevel = staticCompositionLocalOf { ContrastLevel.Standard }

/**
 * Whether a modal blurs the content behind it.
 *
 * Defaults to true outside a theme so an overlay rendered on its own — as the
 * contract suite does — behaves the way it does in an app.
 */
internal val LocalBackdropBlur = staticCompositionLocalOf { true }
