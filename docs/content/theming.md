# Theming

*Also on this page: `KontourTheme`, `ProvideTokens`.*

How to change what the system looks like without editing a component.

## The default is monochrome, plus one violet

The whole palette is ink, white and a grey ramp for everything structural,
**Kontour Labs' violet**, `#BB86FC`, for the one role that has to say
"interactive", and the four conventional status hues. Switches, sliders,
checkboxes, progress and the floating action button are drawn in `primary`,
which stays ink. So the violet appears where something is selected, focused,
linked or chosen, and not on every control.

`#BB86FC` is 2.65:1 on white, which is fine for a mark and too little for words.
So the light accent is `#7C37BE`, the same hue (303° in OKLCH) at a lightness
that carries white text, and `#BB86FC` is the light `brand`. In dark, where it
is 7.07:1 on ink, it is the accent as well. Every tint and text colour in the
family sits on that one hue.

An app with its own colour replaces three tokens, `accent`, `brand` and
`focusRing`, and nothing else changes.

<!--compose-->

**There is an example to copy in this repository.** `GTurbo`, in
`compose/ui-catalog/src/commonMain/kotlin/io/kontour/ui/demo/theme/GTurbo.kt`,
is a near-black, red-accented, small-cornered design that shares no value with
the default. Every colour in it was sampled from the design's own pixels. Its
contrast is checked against WCAG on every build, and it is photographed beside
the built-in schemes in `compose/ui-catalog/screenshots/theme-gturbo-dark.png`.
It compiles, so it stays up to date.

<!--/compose-->

---

## Installing the theme

<!--compose-->

```kotlin
KontourTheme {
    AppRoot()
}
```

Call it once, at the root. Everything in `io.kontour.ui` reads its tokens from
here and throws outside it, so a component is never silently drawn in the wrong
palette.

By default it takes dark mode, contrast tier and reduced motion from the
operating system, and follows all three live.
[`accessibility.md`](accessibility.md#contrast-tiers) says which platform
setting drives which.

<!--/compose-->

<!--svelte-->

```svelte
<!-- The root `+layout.svelte` -->
<KontourTheme>{@render children()}</KontourTheme>
```

Use it once, at the root. In Svelte every component reads its tokens from here,
as CSS variables, and one that needs more **throws** outside it.
[Installing](installing.md) has the whole layout.

By default the reader's device decides dark mode, contrast and reduced motion.
That is done in CSS, so the page is right before any JavaScript has run, and it
follows all three live.

<!--/svelte-->

**A change of theme is a cut**, light to dark in one frame. Pass
`animateThemeChanges` for a cross-fade, which is never used under reduced
motion.

<!--compose-->

Either way every control moves with the theme, on its frames: a button, a
switch, a tab or a chip does not fade on its own behind a page that has already
changed. A control's own change (pressed, disabled, selected) still fades.

<!--/compose-->

<!--compose-->

**It also tells the host whether the app is drawing dark or light.** Every
platform has parts outside the canvas that pick their colours from a flag the
host owns: Android's status and navigation bar icons, iOS's status bar, a
browser's scrollbars and mobile address bar. By default they follow the
*system's* appearance. For an app with its own dark switch that is the wrong
guess: force dark under a light phone, and the clock and the battery stay dark
on a dark bar.

The outermost `KontourTheme` sets the flag from the scheme it resolved, so the
host only has to let it draw edge to edge.

A nested `KontourTheme`, such as one screen forcing dark over a light app, does
not set it. It provides tokens again for its subtree, and the window belongs to
the app.

On web the flag is the document's `color-scheme`. It follows the app's own
switch in both directions: dark on under a light system, and off under a dark
one.

<!--/compose-->

<!--svelte-->

In Svelte **the outermost theme also marks `<html>`**, so the page's own
scrollbars and a phone's address bar go dark with the app, and
`var(--k-colour-background)` on `html` follows. A ground of your own is only
inside the theme, so give `html` that one yourself. A theme inside another marks
nothing, because the window belongs to the app.

<!--/svelte-->

---

## Overriding

Every token group is given on its own, so you can override one and inherit the
rest.

**Force a mode for one screen:**

<!--compose-->

```kotlin
ProvideTokens(colours = kontourColourScheme(dark = true)) { MapScreen() }
```

> **Call `KontourTheme` once, at the root, and `ProvideTokens` after it.**
>
> A nested `KontourTheme` does **not** inherit, with two exceptions: the
> reader's `contrast` and `reduceMotion`, which it takes from the theme around
> it. Every other parameter you leave out gets its *default* again, and those
> defaults build fresh tokens.
>
> So `KontourTheme(strings = german) { KontourTheme(darkTheme = true) { … } }`
> puts every string back into English. It also resets `HapticsLevel.Off` to
> `Standard`, and discards a custom `spacing`, `sizing` or `motion`. Nothing
> errors, so it is easy to miss.
>
> `ProvideTokens` defaults every parameter to the value already in scope, so an
> argument you do not pass does not change. Both behaviours are asserted on
> every build.
>
> Do not write your own either.
> `CompositionLocalProvider(LocalColourScheme provides scheme)` installs the
> scheme, and leaves every `Text` and `Icon` below it drawing in the *old*
> palette's content colour. `LocalContentColour` is derived where `KontourTheme`
> provides it, and providing the scheme again does not derive it again.

**Overscroll is the platform's, and the theme records it.** `KontourTheme` wraps
the `LocalOverscrollFactory` it finds, Android's stretch or iOS's bounce, so
each effect also records how far it has taken its content past an end. A
scrollbar's thumb gives way by that much. The effect itself draws as it always
did.

A factory an app provides *above* the theme is wrapped the same way. One
provided *below* it is used as it is, and a scrollbar on a scroller under it
does not give way. Where there is no factory, as on a desktop, nothing is
wrapped.

<!--/compose-->

<!--svelte-->

```svelte
<KontourTheme darkTheme>
	<MapPage />
</KontourTheme>
```

In Svelte a `KontourTheme` inside another **changes only what it is given**. It
keeps the rest from the one round it: the words, the haptics, the reader's
contrast, your own colours.

<!--/svelte-->

**Change the words the library puts on screen:**

<!--compose-->

```kotlin
KontourTheme(
    strings = Strings(
        dismiss = "Schließen",
        back = "Zurück",
        pullToRefresh = "Zum Aktualisieren ziehen",
    ),
) { AppRoot() }
```

`Strings` is a token group like the rest. It holds every word the library draws
that you did not supply. Each component
still takes its own parameter, which defaults from here. So you can change a
word in one place, or across the app with one argument.

There is one field per idea and not per parameter: `SheetHeader`, `SideSheet`
and `ModalBottomSheet` all say "Close", and all three read `strings.close`. A
phrase with a number in it takes a `Quantity`, so a translation picks its own
plural form and word order. `Strings.from` reads every field from whatever
resource system an app already uses. [Localisation](localisation.md#words) has
the recipes. The library ships no translations of its own.

<!--/compose-->

<!--svelte-->

```svelte
<KontourTheme strings={{ dismiss: 'Schließen', back: 'Zurück' }}>
```

In Svelte `strings` holds every word the library says that you did not supply.
One left out is the enclosing theme's, and English at the root. There is one for
each idea and not for each component, so everything that says "Close" says
`strings.close`. A component's own prop still wins at one place. A phrase with a
number in it is a function. [Localisation](localisation.md#words) has the
recipes. The library ships no translations.

<!--/svelte-->

**Let an in-app setting win over the OS:**

<!--compose-->

```kotlin
KontourTheme(
    darkTheme = when (prefs.theme) {
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
        ThemePreference.System -> isSystemInDarkTheme()
    },
    reduceMotion = prefs.reduceMotion ?: platformPrefersReducedMotion(),
) { AppRoot() }
```

<!--/compose-->

<!--svelte-->

```svelte
<KontourTheme darkTheme={prefs.theme === 'system' ? undefined : prefs.theme === 'dark'} reduceMotion={prefs.reduceMotion}>
```

In Svelte, `undefined` leaves it to the device. The server has to know the
choice as well, or the first paint is the device's. `Appearance`, in
[installing](installing.md), keeps it in a cookie.

<!--/svelte-->

**Change the accent:**

<!--compose-->

```kotlin
KontourTheme(
    colours = lightColourScheme(
        // `accent` is a `StatusColours`, not a `Color` — it is a whole tone, the
        // same shape as `success` and `danger`, because a component that takes a
        // tone has to be able to take this one.
        accent = StatusColours(
            solid = Color(0xFF0B6E99),
            onSolid = Color.White,
            container = Color(0xFFE3F2FA),
            onContainer = Color(0xFF083D55),
            border = Color(0xFFBEE0EF),
        ),
        focusRing = Color(0xFF0B6E99),
    ),
) { AppRoot() }
```

Set the whole tone together, so the five values are consistent. With `solid`
changed on its own, the label on a `ButtonVariant.Accent` can't be read.

`lightColourScheme()` and `darkColourScheme()` default every parameter, so this
keeps the rest of the palette.

<!--/compose-->

<!--svelte-->

<!--sample:ThemingAccent-->
```svelte
<script lang="ts">
	import { KontourTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- One set of colours for light and one for dark. What is left out keeps the default. -->
<KontourTheme
	colours={{
		light: {
			accent: { solid: '#0B6E99', onSolid: '#FFFFFF', container: '#E3F2FA', onContainer: '#083D55', border: '#BEE0EF' },
			focusRing: '#0B6E99',
		},
		dark: {
			accent: { solid: '#4FC3F7', onSolid: '#002E3F', container: '#0A2A38', onContainer: '#B3E5FC', border: '#17495E' },
			focusRing: '#4FC3F7',
		},
	}}
>
	{@render children()}
</KontourTheme>
```

In Svelte, colours given on their own, and not as `light` and `dark`, are used
in both. That suits little but a brand's mark. Give the whole tone, all five:
`solid` on its own has a label on it that was chosen for another colour.

<!--/svelte-->

**Change the typeface:**

<!--compose-->

```kotlin
KontourTheme(typography = kontourTypography(myBrandFamily, jetBrainsMonoFontFamily())) { … }
```

The scale (sizes, weights, line heights, tracking) is kept, and only the family
changes. Name the mono face as well. Left out, the brand face takes the mono
role too, and code and figures stop being monospaced.

<!--/compose-->

<!--svelte-->

In Svelte every style draws in one of two CSS variables. Set your own in the
root layout, and load the font with `@font-face`:

```css
:global(html:root) {
	--k-font-text: 'Brand Sans', sans-serif;
}
```

The scale is kept: the sizes, the weights, the line heights and the tracking.
The mono face is `--k-font-mono`, and stays as it is. To change one style, give
it to the theme: `typography={{ titleLarge: { size: 20, weight: 700 } }}`. The
size is in pixels, and is written in `rem`.

<!--/svelte-->

**Square it off:**

```kotlin
KontourTheme(shapes = squareShapes()) { AppRoot() }
```

```svelte
<KontourTheme shapes={squareShapes()}>{@render children()}</KontourTheme>
```

Every corner the library draws comes from the shape scale, including the ends of
a progress bar, the dots on a calendar and the track a spinner runs round. So
one argument squares all of them. A radio button stays round.

There are three things to choose. A `corner` of 3 takes the sharpness off,
`roundPills` keeps avatars, switches, dots, spinners and progress rings round,
and a round `lineCap` keeps the ends of lines soft. [Tokens](tokens.md#shape)
has the detail.

**Change a component's geometry, everywhere:**

<!--compose-->

```kotlin
KontourTheme(
    componentDefaults = ComponentDefaults(
        uppercaseLabels = true,
        buttonPaddingMedium = 16.dp,
        navRailExpandedWidth = 240.dp,
    ),
) { … }
```

<!--/compose-->

<!--svelte-->

<!--sample:ThemingGeometry-->
```svelte
<script lang="ts">
	import { KontourTheme, squareShapes } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<KontourTheme shapes={squareShapes({ corner: 3 })} componentDefaults={{ uppercaseLabels: true, buttonPaddingMedium: 16, navRailExpandedWidth: 240 }}>
	{@render children()}
</KontourTheme>
```

<!--/svelte-->

`ComponentDefaults` holds the geometry an app may want to change everywhere,
such as tighter buttons. Other geometry is in the per-component `*Defaults`
objects, forty-odd of them, and each is overridden at a single call site.

A constant belongs on `ComponentDefaults` when **a different design system would
plausibly change it** and **no existing family can carry it**. Most do not. A
menu's minimum width and a rating's five stars are facts about the component. A
control's corner is already the shape scale's `control`, its border weight the
sizing's `borderWidth` and its spring the motion's. What is left is button and
row density, navigation geometry, the widths of overlays and sheets, and the
backdrop's settings.

`uppercaseLabels` is the one field that is not a measurement. It is here because
a type style can't carry casing. It applies to the words the library draws **on
a control**: a button, an extended FAB, a tag, a chip, a tab, a segmented
control's options and a field's label. It does not apply to dialog titles,
banner messages, list rows or menu items, which are prose.

<!--compose-->

Writing `Text("Save")` inside a slot instead of `+"Save"` opts out, as it opts
out of the slot's line limit and text style.

Overriding tokens mid-tree is cheap: `ProvideTokens` provides locals and nothing
else, and a nested `KontourTheme` does not install a second input-modality
tracker. But a nested theme silently discards what the note under
[Overriding](#overriding) lists, so use `ProvideTokens` for every override below
the root.

<!--/compose-->

---

## Physical feedback

Components declare an **intent**, which is what just happened from the user's
point of view. One dispatcher decides what that feels like, so you can retune or
mute the whole app's haptics in one place:

```kotlin
KontourTheme(hapticsLevel = HapticsLevel.Reduced) { AppRoot() }

// or replace the mapping outright
KontourTheme(feedback = FeedbackDispatcher { intent -> myEngine.play(intent) }) { AppRoot() }
```

```svelte
<KontourTheme hapticsLevel="reduced">{@render children()}</KontourTheme>

<!-- or replace the mapping outright -->
<KontourTheme feedback={{ perform: (intent) => engine.play(intent) }}>{@render children()}</KontourTheme>
```

<!--svelte-->

In Svelte an intent and a level are strings in camel case: this page's `DragThreshold` is
`'dragThreshold'`, and `Standard` is `'standard'`. Some of the components in the tables below
are not in the Svelte library yet.

**Only Chrome on Android vibrates**, and Safari plays nothing on any device. So
feedback is an extra there, and never the only sign of anything.

<!--/svelte-->

There are four levels, and **`Standard` is the default**:

| | Allows |
|---|---|
| `Off` | Nothing. A kiosk, a test, or a reader who has asked for silence. |
| `Reduced` | Outcomes only. A drag still reports arriving somewhere, crossing a threshold either way, or running into a wall. It drops the ones that report progress: a press answered (`Tap`, `ToggleOn`, `ToggleOff`), a detent or a resting place going past (`Tick`, `Snap`, `Selection`), a slider's texture (`Scrub`), two thumbs meeting (`Bump`), a key, a hold's rumble, a drop settling (`GestureEnd`). |
| `Standard` | Everything a control does under a finger: taps, detents, thresholds, outcomes. |
| `Full` | Every intent, `KeyPress` included. |

<!--compose-->

**The app's own haptics read the level from `LocalHapticsLevel`.** The level
filters what goes through the dispatcher. A haptic an app plays itself, through
`LocalHaptics` or the platform's, never passes it. So check the level first, and
follow the library's rule: outcomes from `Reduced`, progress from `Standard`.

```kotlin
val level = LocalHapticsLevel.current
val haptics = LocalHaptics.current
if (level >= HapticsLevel.Standard) haptics?.play(HapticEffect.Primitive.LowTick(strength = 0.4f))
```

Added in 0.5.13.

<!--/compose-->

<!--svelte-->

**The app's own haptics ask the level**, in Svelte as `useFeedback().level`. A
haptic an app plays itself, through `useFeedback().haptics`, isn't filtered by
it. So follow the library's rule: outcomes from `reduced`, progress from
`standard`.

<!--/svelte-->

`KeyPress` is the only difference between the top two levels. It is the one
intent **nothing in the library performs**, and the only decorative one.
Everything else a reader can feel is on at `Standard`.

No call site needs a platform check: a device that cannot vibrate plays nothing.
Nor does one need a rate limit. Every intent that arrives in a stream shares
one, so a slider's ticks and a chip's tap forty milliseconds later are one
rattle and not two.

### What plays them

<!--compose-->

**The [`:haptics`](haptics.md) module.** The theme's dispatcher looks each
intent up in one table, `FeedbackIntent.defaultEffect`, and plays that effect on
a player the module makes for the platform:

- On Android, composition primitives on a phone that has them, tuned by its
  maker for its own actuator, at any strength. On a phone that does not, its
  feedback constants.
- On an iPhone, UIKit's feedback generators, with Core Haptics for the rumble.
- In a browser, the Vibration API.
- On the desktop, a Mac's Force Touch trackpad.

What an interaction gets is decided here, and how a platform plays it is decided
there.

<!--/compose-->

<!--svelte-->

**The [haptics](haptics.md) package**, in Svelte. The theme looks each intent up
in one table, `defaultEffects`, and plays that effect through the browser's
Vibration API. What an interaction gets is decided here, and how a browser plays
it is decided there.

<!--/svelte-->

| Intent | Effect | What it is |
|---|---|---|
| `Tick` | `Selection(fine = true)` | The lightest selection tick: a texture going past. |
| `Scrub` | `LowTick(0.6)`, scaled by the drag's speed | A grain of a continuous drag: faint at a crawl, full when flung. |
| `Snap` | `Selection()` | A notch firmer: a resting place. |
| `Tap` | `Impact(Light)` | A light impact: a control answering a press. |
| `ToggleOn` / `ToggleOff` | `Toggle(on = true)` / `Toggle(on = false)` | A crisp tick on, a low one off. |
| `DragThreshold` / `DragThresholdBack` | `Threshold(activate = true)` / `Threshold(activate = false)` | In, and the softer way back out. |
| `Limit` | `Thud(0.6)` | A dull knock against a wall. |
| `Bump` | `Impact(Soft, 0.7)` | Two parts of one control meeting. Lighter than a wall, because the other one gives. |
| `LongPress` | `LongPress()` | The platform's own long press. |
| `Hold` | a rumble, from 15% to 45%, at 20% sharpness | Faint and building, for as long as it is held. |
| `GestureEnd` | `Impact(Soft, 0.6)` | A soft landing. |
| `Confirm` / `Warn` / `Reject` | `Notification(Success / Warning / Error)` | The platform's own three. iOS has a warning of its own, so `Warn` and `Reject` are separate. |
| `Selection`, `KeyPress` | `Selection()`, `KeyPress()` | Performed by nothing in the library. |

<!--compose-->

Every strength is a starting point set by feel. The catalog's **Haptics** page
is where to feel them. It plays each intent the way the components do, each
effect at any strength, and a rumble with live controls. It also has a tuner
that rewrites this table in place and prints the result as Kotlin.

**`LocalHaptics` replaces the player** for a subtree: a `RecordingHaptics` in a
test, to read back what a gesture played, or `Haptics.None` for screenshots.
Replacing `LocalFeedback` replaces the whole mapping.

<!--/compose-->

<!--svelte-->

In Svelte, `<KontourTheme haptics={player}>` replaces the player: a `RecordingHaptics` in a
test, to read back what a gesture played, or `noHaptics` for a picture.

<!--/svelte-->

There are also five feels, which describe the policy in words. Three of them are
one pulse of increasing weight, and are declared lightest first. The other two
are rhythms and are not on that scale, so `Danger` is neither heavier nor
lighter than `Heavy`. The theme's own dispatcher plays effects and not feels. A
dispatcher of your own that wants only a weight can ask for one, from
`FeedbackIntent.feel` in Compose and `feedbackFeels` in Svelte.

| Feel | Which intents | What it is |
|---|---|---|
| `Light` | `Tick`, `Scrub`, `ToggleOff`, `DragThresholdBack`, `Bump`, `Hold`, `GestureEnd`, `KeyPress` | A texture going past, a soft meeting, or the softer half of a pair. |
| `Medium` | `Tap`, `ToggleOn`, `Snap`, `Selection`, `DragThreshold`, `Limit` | A control answering, a resting place passed, what letting go will do changing, a wall. One event. |
| `Heavy` | `LongPress` | A threshold held long enough to mean something. |
| `Success` | `Confirm` | It worked. |
| `Danger` | `Reject`, `Warn` | It was refused, or it is about to be irreversible. |

<!--compose-->

**Why not Compose's own `HapticFeedback`?** It is the platform's fixed constants
and nothing else. It has no strength, so a stream of detents was a key click
(`VirtualKey`) for each row of a drum, and felt heavy. It has no rumble, so a
hold was a tick every 70ms. The module keeps the constants for the phones that
have nothing better.

<!--/compose-->

**The rate** is separate from weight. `DetentTicker` will not fire twice inside
80ms, which is a quarter duty cycle, so a flung wheel is not a continuous buzz.
`Tap` and the toggles are limited too, because three chips answering inside
eighty milliseconds are one rattle to the hand.

<!--compose-->

**`android.permission.VIBRATE`** is declared by the module and merged into an
app. It is a normal permission, granted at install and never prompted for, and
the primitives and the rumble need it. They are played as touch feedback, so the
system's touch-vibration setting and intensity apply to them. An app that
removes the permission (`tools:node="remove"`) gets the system's feedback
constants instead, which need none.

<!--/compose-->

**There are no haptics at all** on these, and that is not a bug:

- **Safari**, on any device, has no Vibration API. An iPhone plays nothing on
  the mobile web. Native iOS is unaffected.
- **An iPad** has no Taptic Engine.
- **Windows and Linux desktops.** A Mac answers through a Force Touch trackpad,
  on Java 22 or later, and only while a finger is on it.
- **A browser before the first touch.** Chrome ignores vibration until the
  reader has interacted with the page.

### What the library buzzes for

There are two tiers. **An outcome reports something the user could not otherwise
tell**, and plays at every level above `Off`. **A tap acknowledges a press** on
a control whose job is to answer one. It says nothing the eye is not also
getting, so it is the tier a level can drop. Everything not on a row below is
silent whatever the level:

| Fires | Where | Why |
|---|---|---|
| A **detent crossed under a finger** | `Slider`, `RangeSlider`, `Knob`, `WheelPicker`, `Rating` dragged, `ColourPicker`'s palette, a `DateRangePicker`'s range drawn day by day, `ActivityCalendar` scrubbed, a `Scrubber` dragged or thrown from one of its parts into the next, a `Chart` scrubbed from place to place, a `SectorChart` stepped round its parts, `IndexScroller` run down | `Tick`, the lightest selection tick. The finger is between two values and the eye is on something else. All of them go through `DetentTicker`, which has the once-per-crossing guard and the rate limit. A rating's marks are here and not with the presses, because a click per star, twice with halves, felt heavy against every other drag. |
| A **resting place passed under a finger** | `SegmentedControl` dragged, a `NavBar`'s, a `NavRail`'s or a `TabBar`'s marker dragged, `TabBar` swiped, `BottomSheet`, `Carousel` and its page indicator or `ThumbnailStrip` scrubbed, `ReorderableItem`, `Modifier.dragSource` and `dragItems` carried to a new place, a `DocumentTabs` tab dragged along its strip, an `EventCalendar` swiped to a day, week, month or year, and an event carried, stretched or drawn out on it a step at a time | `Snap`, a notch firmer than a detent, for a few large steps: a segment, a tab, a detent the sheet will settle on, a page, a row's new slot. Android's own pair is `SEGMENT_FREQUENT_TICK` and `SEGMENT_TICK`, and this is the second. iOS has one selection tick, and plays both the same. It is not rate-limited, because a row the hand did not feel move is one the eye has to go looking for. A released flick is still the hand's gesture, so the page or detent it lands on is reported too. One reached in code is not. |
| A **threshold passed** | `PullToRefresh`, `SwipeActions`, `Switch` dragged, `Toast` swiped, `BottomSheet` dragged towards hidden, a date range paged mid-drag, a `DocumentTabs` tab pulled off its strip, and onto another | What letting go will do has just changed, and nothing on screen said so first. It is `DragThreshold` on the way in, and the softer `DragThresholdBack` on the way back out. Every line has a little slack on the way back, so a finger resting on it is one report and not one a frame. |
| A **control without steps dragged** | `Slider`, `RangeSlider`, `Knob`, `ColourPicker`'s square and its hue and opacity tracks | `Scrub`, a texture: faint grains a fortieth of the travel apart, closer and firmer the faster the value moves, and nothing while it is still. Each grain has a strength of its own, so the hand feels the speed. They share the rate floor, at 50ms and not a detent's 80, because a texture is meant to run together at speed. A stepped control has its detents instead. |
| A **slider run into its end** | `Slider`, `RangeSlider`, `Knob`, `Scrubber`, `ColourPicker`'s square and tracks, `PaneScaffold`'s divider | `Limit`, a dull knock and not a click, once per wall a drag runs into. Holding against the stop is one report, and backing off and pushing again is another. A finger held against the stop trembles, so the wall re-arms only once the drag has come 4% of the travel clear of it. It uses the finger's position and not the drawn squash, so it reports under reduced motion too. |
| A **range's thumbs meeting** | `RangeSlider` | `Bump`, a soft knock lighter than a wall, once as the dragged thumb reaches the other. Shoving it on is the same meeting, and parting and meeting again is another. A drag that starts with the two together has to part them first. |
| An **action arriving under a finger** | `SwipeActions` | `Tick`, soft, as each action reaches its full size while the row is dragged. The actions come out one after the other. It plays only as they grow, and re-arms with a little slack, so a finger resting on the moment is one tick. |
| A **hold under way** | `CalendarMonth` held past its edge day mid-drag, `AnimatedCounter` warning of a fall | `Hold`, which is *sustained*: a faint continuous rumble that builds as the ring fills, for as long as holding on will do something, so the wait doesn't feel stuck. It stops before the outcome, which is its own threshold. A counter's warning is the same rumble, taken only half way up its ramp, for as long as its digits shake. Dropped under `Reduced`, with the other haptics that report progress. |
| A **long press becoming a gesture** | `Menu`, `Tooltip`, `ReorderableItem`, `Modifier.dragSource` and `dragItems` held, a `DocumentTabs` tab held, `ActivityCalendar` scrubbed, an `EventCalendar`'s event or empty time held, a `Chart` held to mark a range, `Modifier.pressable` long-pressed | The press has been held long enough to mean something, and nothing has visibly happened yet. A dragged row's landing is a soft `GestureEnd`, only after a move: one put straight back plays nothing. A carried card let go over a target that will not take it is a `Reject` on its way home. `Modifier.pressable` gives a component of your own the same report, with the platform's own long-press buzz turned off so it is felt once. |
| A **destructive question arriving** | `AlertDialog(destructive = true)`, and a `Dialog` whose `actions` hold a `confirm(destructive = true)` | `Warn`, the platform's own warning. The only one that fires *before* the thing it is about. Once per question, from either. Optional: see `hapticWarning`. |
| A **full swipe done** | `SwipeActions` | `Confirm`, as the drawn tick completes, on a swipe the hand let go of. With the tick off, it plays as the action runs. A tapped action is the same, as its tick completes. |
| A **menu's items arriving** | `FabMenu` | `GestureEnd`, once for each item on the frame it lands, softer each time. The items are 50ms apart, so each is felt on its own. Under reduced motion, where nothing flies, there is one. Nothing on the way back. |
| A **toggle flipped by a press** | `Checkbox`, `Switch` tapped, `IconToggleButton`, a password field's reveal, `Chip`, `SelectionRow`, `Table` selected, `MultiSelect`, a chart's legend entry hiding its series | `ToggleOn` or `ToggleOff` by the value it is changing to: a crisp tick on, a low one off, Android 14's pair for this. It shares the tap's rate limit. A row answers for the control in it, which stays silent inside the row. |
| A **control answering a press** | `RadioButton`, `SegmentedControl`, `Stepper`, `Rating`, `ColourSwatchPicker`, `ColourPicker`'s palette, `CalendarMonth`, `ActivityCalendar`, `Accordion`, `ExpandingListItem`, `DisclosureListItem`, a `NavScope` group's disclosure, `AnimatedCounter` landing a fall it warned of | `Tap`, a light impact, a step above the texture of a detent going past. Anything that picks a value answers only a change: a radio, a segment, a swatch, a day or a score pressed on the choice already made says nothing. A counter is not a control, and taps only where it was asked to warn. Every one of them goes through one helper, with one shared rate limit. |

Nothing else does. A `Button` press, a tab, a menu item, a page control, a
navigation destination and a stepped slider that is *tapped* and not dragged are
all silent at every `HapticsLevel`, because they perform no intent at all.

**Nor does a pointer passing over anything.** A Mac plays these on its trackpad,
under the finger that is moving the pointer, so a chart would tick for each
place the pointer crossed. A hover (a pointer moving, arriving or leaving with
no button or finger down) plays nothing, whatever it changes on screen.

<!--compose-->

The theme keeps that rule. It watches each pointer event at its root, and every
helper above (`DetentTicker`, `rememberTapFeedback`, `rememberToggleFeedback`,
`rememberHoldFeedback`) asks it before playing. So a component of your own that
ticks from a hover is quiet on one too. A click, a drag with the button held, a
scroll and a trackpad's pan are not hovers: a slider dragged on a Mac's trackpad
ticks there as it does under a finger on a phone.

<!--/compose-->

**A slider has an end stop**, because the thumb is under the finger doing the
pushing, and the value the finger is after is somewhere else on the screen. It
is on the sliders only. The carousel's first and last page and the wheel's ends
stay silent: a hand turning a wheel is already told about every row it crosses,
so a report for the last one adds nothing.

**A button is left out on purpose.** It may appear twenty times on a screen, and
its press is already answered by a state change, a navigation or a dialog. The
tap row above is for controls that change a *value* under your finger and show
it in a mark small enough to miss.

The switch is on two rows. Tapping it is a decision you made, and reports as a
tap. Dragging it past its midpoint is a threshold you cannot see coming, and
reports as the heavier threshold.

<!--compose-->

### Why it used to do much more

The library previously fired on **57** call sites. Every `clickable` and every
`toggleable` in it buzzed, so a form with a dozen fields was a dozen vibrations.
A stepped slider fired on the press *and* on the release for a gesture that
crossed nothing. A swipe row fired four different intents across one swipe: a
tick per action width uncovered, the commit threshold, a confirmation when the
action ran, and a settle when the row came back. A `WheelPicker` fired the
moment it was composed, before anything touched it, so opening a `TimePicker`
was three buzzes.

**Ten sites are left, for more than thirty components.** Many controls still
answer a press, and on and off feel different, but they share the calls.

Two shared helpers do that. `DetentTicker` is one call site for every snapping
component in the library, such as the sheet's detents, the carousel's pages, the
toast's threshold and the switch's midpoint, so a component joining it adds
none. `rememberTapFeedback` is one more, for every control that answers a press.
Between them the twenty-eight components on the table above share two `perform`
calls, so they share the rate floor too.

The other sites are shared in the same way. The switch and `SwipeActions`' point
of no return go through the ticker, because a threshold is a detent with two
sides, and so do `PullToRefresh` and a reorder's crossings. A hold is a site of
its own, because a *sustained* haptic is a call site too, and so are the toggle
helper and a slider's texture. There is one helper for every long press, and one
call for a swipe's confirmation by either of its routes.

The two-tier rule above removed the original forty-seven. The build holds it
with a count: it fails if the number goes up without the table going with it.
Components are held to it by intent and not by haptic. One that performs no
intent is silent under every level *and* under a replacement dispatcher.

### Every site, before and after

This is what the count is made of. Read it when the answer to "should this
buzz?" is not obvious: each row has the reason for what was removed or added.

| Component | Fired | Now | Why |
|---|---|---|---|
| `Slider` | `Tick` on press, `Tick` per step dragged, `GestureEnd` on release | `Tick` per step **dragged**, or `Scrub` without steps; `Limit` on running into either end | A tap sets a value without travelling, so it crosses no detent. The release crosses nothing either. The end stop is a dull knock and not a click, because a wall is not a choice. Without steps the drag was silent from end to end, and now has a texture. |
| `RangeSlider` | The same three | `Tick` per step dragged, or `Scrub` without steps; `Limit` at either end of the track; `Bump` as one thumb meets the other | The slider's rule, with two handles. Running into the other thumb is the lightest knock there is, once per meeting. |
| `Scrubber` | Nothing: new in 0.5.14 | `Tick` for each boundary between its parts dragged across; `Limit` on running into either end | A timeline's parts are its detents, the places a reader dragging through it while watching the screen above wants to feel. There is nothing between them, because a texture over a band hours long would have no meaning. A press that lands on the playhead's new place crosses nothing, as a slider's does. A throw ticks at the boundaries it carries across and knocks at an end it runs into, as a finger would. |
| `Knob` | — | `Tick` per step turned **or spun past**, or `Scrub` without steps; `Limit` on running into either end | Built to the slider's rule from the start. A spin after a flick is still the user's gesture, so its steps tick and its texture fades as it slows. Keys and assistive actions set a value without travelling and are silent. |
| `WheelPicker` | `Tick` on composition, `Tick` per row, `Tick` through a caller's spring | `Tick` per row | `snapshotFlow` emits its current value first, so every wheel buzzed on arrival: three for a `TimePicker`, before the screen had finished appearing. A `Reject` at the first or last value was tried and removed. A drum is turned without being looked at, but it had already reported every row on the way. |
| `SegmentedControl` | `Selection` on tap, `GestureEnd` on release | `Snap` per segment **crossed**, `Tap` on a change | A thumb sliding past a segment passes a resting place. Those are a few large steps, so it is a `Snap` and not a detent's `Tick`. A press reports that the control took it. The `GestureEnd` went because the eye is on the thumb as it arrives. |
| `TabBar` | `Selection` on tap ×2 | `Snap` per tab crossed by a **swipe**, or by the dragged marker | The same distinction. Tapping a tab is watched, and swiping past one is not. |
| `NavBar`, `NavRail` | — | `Snap` per destination the dragged marker **crosses** | The segmented control's rule for the same gesture. Nothing on a tap, and nothing on the lift: choosing a destination changes the page, which the eye is on. |
| `ReorderableItem` | `LongPress`, `GestureEnd` on drop | `LongPress` (touch only), `Snap` per position change, a soft `GestureEnd` on a drop that moved | The position changes are the news, once per gap crossed, through the ticker with an index that only goes up. The drop is a soft landing after them, and nothing for a row picked up and put straight back. The long press does not fire on the mouse-and-handle path, where there is no threshold to announce. |
| `PullToRefresh` | `DragThreshold` | `DragThreshold`, and `DragThresholdBack` backing off | One says letting go will do something, and the softer one says it no longer will. Letting go past it is neither: the indicator going home is the refresh starting. |
| `SwipeActions` | `Tick` per action width, `DragThreshold`, `Confirm` on run, `GestureEnd` on settle | A soft `Tick` as each action reaches full size, `DragThreshold` at the point of no return, `DragThresholdBack` backing off it, `Confirm` as the drawn tick completes (or as the action runs, with the tick off) | The line past which letting go runs the action is reported through `DetentTicker` as a two-sided threshold. The confirmation is the one thing the eye and the hand should both get. It is only for a release, so a row moved in code is silent. The tick is not per `actionWidth` crossed. It plays as each action arrives at its full size, one after the other, only growing, and only under a finger or a trackpad. |
| `Switch` | `Selection` on tap, and on the crossing, and on release | `ToggleOn` / `ToggleOff` on a tap, `DragThreshold` / `DragThresholdBack` on the **crossing** of a drag | Two gestures, two different reports. The drag commits as the thumb goes over the midpoint, so what letting go will do changes under the finger and nothing on screen has said so. The tap reports because a silent switch seemed dead next to a checkbox that answers. On and off feel different, both ways. |
| `BottomSheet` | — | `Snap` per detent **dragged** across or flicked onto, `DragThreshold` / `DragThresholdBack` towards and away from hidden | `targetDetent` changes the instant a drag passes the threshold, but it also changes when code calls `animateTo`, and a sheet should not buzz when it is opened in code. `SheetState.draggedByHand` tells the two apart, from the drag's own interaction source. The settle a release starts is still the hand's, and reports where it lands. Hidden is a dismissal and not a resting place, so it is a threshold, as a toast's is. |
| `Carousel` | — | `Snap` per page crossed **under a finger**, and the page a flick lands on | A carousel's pages are resting places: the card snaps to one and rests there, and the eye is on the card and not on a counter. A page reached any other way is not reported: the accessibility actions, the indicator's dots and an autoplay all call `scrollToPage`. A `PageIndicator` dragged along reports the pages it passes itself, and the carousel following it stays quiet. A short flick onto the next card counts, although the finger lifts before the page changes. |
| `ThumbnailStrip` | — | `Snap` per page crossed as the strip is dragged | The strip is a carousel's pages dragged by their thumbnails, so it feels as the carousel does: a page passed under the finger, once each. A thumbnail pressed, a key or a screen reader's action goes there quietly, as a dot pressed does. |
| `Toast` | — | `DragThreshold` as the swipe passes its dismiss point, `DragThresholdBack` coming back | One report at the one moment in the gesture that has a consequence, and the softer one undoing it. The threshold is *derived from the release's own condition*, so one expression decides the buzz and the dismissal. |
| `AlertDialog` | — | `Warn`, for a destructive alert | The only haptic that fires for something that has **not** happened yet. Opt-out, and it does nothing on a non-destructive alert however it is set. |
| `Dialog` | — | `Warn`, for a destructive `confirm` in its `actions` | The same warning, from the same place in the code, for the same question asked with a form: type the account's email to delete it. Once as the dialog arrives, opt-out with the confirm's `hapticWarning`, and never twice from an `AlertDialog`, whose own warning stands in for its confirm's. |
| `Menu`, `Tooltip` | `LongPress` | `LongPress` | The press has been held long enough to mean something and nothing visible has happened yet. |
| `Menu` item | `Selection` | — | A menu item is a button. |
| `Rating` | `Selection` per star, `GestureEnd`, one more on tap | `Tap` for a press that changes the score, `Tick` per mark **dragged** across | A drag is how the value gets *chosen*: every mark the finger passes is a value taken, and the mark is small enough to miss. A `Tap` per mark is a click, twice a star with halves, and a fast drag across five stars felt heavy against every other drag. A mark crossed has a detent's weight. The press that sets the score is a press. |
| `Stepper` | `Tick` ×2 | `Tap` on each button | Not `Tick`, because nothing snaps. A `Tap` acknowledges the press and drops at `Reduced`. Its counter, which rolls with the value, says nothing of its own: a counter taps only where it was asked to warn. |
| `Checkbox`, `RadioButton`, `Chip`, `ColourSwatchPicker` | `Selection`, part of 11 sites | `ToggleOn` / `ToggleOff` for a checkbox and a filter chip, `Tap` for a radio (on a change) and a swatch | The controls the press tier is *for*: a value that changes in a mark a few millimetres across. A toggle reports which way it went. A radio pressed on the choice already made says nothing, because nothing happened. |
| `SelectionRow`, `Select` | `Selection`, the rest of those 11 | `SelectionRow`: what its control would; `Select`: — | A row answers for the control in it, which is given a null callback and stays silent. So a checkbox in a settings row reports as the same checkbox alone does. A select is a field, and answers with a layout change big enough to see. |
| `IconButton`, `FloatingActionButton` | `Selection` ×2, `Confirm` ×3 | — | A button press is the least surprising thing a screen does. |
| `Accordion`, `CalendarMonth` | `Selection`, part of 5 sites | `Tap` | Disclosure and a date cell. A cell in a month grid is the smallest target the library has, and a panel opening beneath the fold is a press whose answer is off screen. |
| `ListItem`, `TimePicker` | `Selection`, the rest of those 5 | — | A row navigates. A `TimePicker` is three `WheelPicker`s that report their own detents and their own ends, and a fourth report would be the same news twice. |
| `Breadcrumbs`, `NavRail`, `NavExpansion`, `NavDestination`, `Pagination` | `Selection`, 6 sites | — | Navigation. The screen changing is the feedback. |
| `ExpandingListItem` | `Selection` | `Tap` | Same case as the accordion, in a list. |
| `DisclosureListItem` | — | `Tap` | The same disclosure, opening inside its own row. |
| `Modifier.pressable` | — | `LongPress` on a long press, nothing on a press | What the library's own long presses report, for a component it does not ship. A press is silent, as a button's is. |
| `ColourPicker` | — | `Tap` for a palette cell pressed, `Tick` per cell dragged across; `Scrub` across the square and along a track, `Limit` at their edges | The palette's cells are detents, since the colour visibly steps, and a press on one answers as a swatch's does. The square and the tracks are continuous sliders, with a slider's texture and ends a finger can lean on. The square's texture follows the distance the cursor travels, and each of its four walls knocks once. |
| `AnimatedCounter` | — | A faint `Hold` rumble while a warning runs and a `Tap` as the number lands, where `warnBefore` asks for one and `hapticWarning` is left on | Once each per warning, for as long as the digits shake and as they settle. A drop landing mid-wiggle is part of the warning already running. It plays in one direction only, and only on a counter that warns, where a falling number is a seat count or a time remaining the reader may be about to act on. A tap on every fall would buzz every second on a seconds countdown, and answer a stepper's minus twice. It plays whether or not motion is reduced, because a reader who asked for less movement sees the drop least. |
| `PaneScaffold` | `DragThreshold`, `GestureEnd` | `Limit` as the divider meets a pane's minimum | The divider has a touch target, and a Mac's trackpad feels it. A divider run into its stop is a slider run into its end. It has no texture, because resizing a pane is not choosing a value. |

Three of those decisions are the most likely to be questioned:

- **A drag across values is a detent, and a press is a press.** A `Rating`'s
  marks tick under a drag, like every other drag across values, because a `Tap`
  each felt like a click per star. The press that sets a score still taps.
  `Reduced` drops both, so no level splits them. `SwipeActions` ticks as each
  action arrives at its full size, which is something on screen. `actionWidth`
  is only arithmetic.
- **A tap onto a detent has not crossed one.** Pressing a stepped slider sets a
  value without travelling, so the tick is gated on the drag. The step index is
  still recorded, or the first pixel of a drag would tick for the step the thumb
  is already on.
- **A drop is softer than the reorders it follows.** `ReorderableItem` reports
  each position change with a `Snap` and the drop with a soft `GestureEnd`. The
  news already happened, once per gap the row crossed.

<!--/compose-->

### Adding your own

Your own components can use all of this. There are two entry points. Choose by
whether the thing you are reporting happens once or keeps happening.

<!--compose-->

**A one-shot.** `LocalFeedback.current` is a `FeedbackDispatcher`, and
`perform(intent)` is all of it. The [`HapticsLevel`](#physical-feedback) is
applied inside, so the call site doesn't have to check whether a reader has
turned haptics down.

```kotlin
val feedback = LocalFeedback.current

Button(onClick = { feedback.perform(FeedbackIntent.Warn); confirm() }) {
    +"Delete"
}
```

<!--/compose-->

<!--svelte-->

**A one-shot.** In Svelte `useFeedback()`, called as the component is set up,
has `perform(intent)`. The [level](#physical-feedback) is applied inside, so
your code doesn't have to check whether a reader has turned haptics down.

```svelte
<script lang="ts">
	const feedback = useFeedback();
</script>

<Button
	variant="danger"
	onclick={() => {
		feedback.perform('warn');
		confirm();
	}}>Delete</Button
>
```

The library's own controls answer a press with `feedback.tap()` and
`feedback.toggle(on)`, which share their rate limit.

<!--/svelte-->

**Anything continuous.** Do *not* call `perform` from inside a drag. A gesture
sits between two values for many frames and reports the same number on each of
them. So a `perform` on "the value is on a detent" fires sixty times a second,
which is one continuous buzz. Use a detent ticker, which guards against that:

<!--sample:FeedbackDetents-->
```svelte
<script lang="ts">
	import { DetentTicker } from '@kontour-labs/ui';

	// A value being chosen: a tick for each step crossed.
	const ticker = new DetentTicker();
	// A line being crossed: 0 on one side of it and 1 on the other.
	const latch = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });

	let width = $state(1);

	function drag(event: PointerEvent) {
		if (!event.buttons) return;
		ticker.at(Math.round(event.offsetX / 24));
		latch.at(event.offsetX > width / 2 ? 1 : 0);
	}
	function release() {
		ticker.reset();
		latch.reset();
	}
</script>

<div role="presentation" bind:clientWidth={width} onpointermove={drag} onpointerup={release} onpointercancel={release}></div>
```

```kotlin
val ticker = rememberDetentTicker()

// in the drag:
ticker.at(nearestNotch)
// when it ends:
ticker.reset()
```

It fires when the index *changes*, and holds a floor of 80ms between reports.
Without the floor, an infinite wheel picker flung fast enough crosses a row
every 8ms.

**A threshold is a detent with two sides.** Pass the drag's threshold, its
softer way back, and an index of 0 or 1. You get one report as the drag passes
the point where letting go would do something, and a softer one if it comes
back:

```kotlin
val latch = rememberDetentTicker(FeedbackIntent.DragThreshold, back = FeedbackIntent.DragThresholdBack)

latch.at(if (past) 1 else 0)
```

`Toast` uses the same mechanism. Derive `past` from the *same expression* the
release acts on. Written twice, the buzz and the commit can stop agreeing.

<!--compose-->

**A toggle** reports which way it went, rate-limited like a tap:

```kotlin
val toggled = rememberToggleFeedback()

Switch(checked = on, onCheckedChange = { toggled(it); on = it })
```

<!--/compose-->

**A hold**, where something will happen if the user keeps holding, is
*sustained*. It is a faint rumble that follows the hold's progress, and stops
when the hold ends or when the component goes.

```kotlin
val hold = rememberHoldFeedback()

hold.start()
try {
    progress.animateTo(1f) { hold.update(value) }
} finally {
    hold.stop()
}
```

<!--sample:FeedbackHold-->
```svelte
<script lang="ts">
	import { HoldFeedback, useFeedback } from '@kontour-labs/ui';

	let { onhold }: { onhold: () => void } = $props();

	const feedback = useFeedback();
	const hold = new HoldFeedback();
	const length = 1200;
	let frame = 0;

	function start() {
		const began = performance.now();
		hold.start();
		const step = () => {
			const through = (performance.now() - began) / length;
			hold.update(through);
			if (through < 1) return void (frame = requestAnimationFrame(step));
			stop();
			feedback.perform('confirm');
			onhold();
		};
		frame = requestAnimationFrame(step);
	}
	function stop() {
		cancelAnimationFrame(frame);
		hold.stop();
	}
</script>

<button onpointerdown={start} onpointerup={stop} onpointercancel={stop}>Hold to end the trip</button>
```

<!--compose-->

**An effect of your own**, outside the intents, is the `:haptics` module's.
`rememberHaptics()` is the player the theme plays through, and `HapticEffect`s
play on it directly. No level applies, so use this for a screen about haptics
and not for a component.

**To replace the dispatcher entirely**, provide your own through
`LocalFeedback`. `FeedbackDispatcher` is a `fun interface`. Use it to route the
library's intents somewhere else, or to silence a subset without touching
`HapticsLevel`.

<!--/compose-->

<!--svelte-->

**An effect of your own**, outside the intents, is played on
`useFeedback().haptics`, and no level applies to it. **To replace the dispatcher
entirely**, use the theme's `feedback`.

<!--/svelte-->

---

## Writing a whole theme

<!--compose-->

A theme is four values. Build them with the factory functions and not the
constructors, so you inherit defaults for anything you do not care about:

```kotlin
object OceanTheme {
    fun colours(dark: Boolean) = if (dark) {
        darkColourScheme(
            accent = StatusColours(
                solid = Color(0xFF4FC3F7),
                onSolid = Color(0xFF002E3F),
                container = Color(0xFF0A2A38),
                onContainer = Color(0xFFB3E5FC),
                border = Color(0xFF17495E),
            ),
            brand = Color(0xFF4FC3F7),
            focusRing = Color(0xFF4FC3F7),
        )
    } else {
        lightColourScheme(
            accent = StatusColours(
                solid = Color(0xFF01579B),
                onSolid = Color(0xFFFFFFFF),
                container = Color(0xFFE1F5FE),
                onContainer = Color(0xFF01426A),
                border = Color(0xFFB6E2F7),
            ),
            brand = Color(0xFF4FC3F7),
            focusRing = Color(0xFF01579B),
        )
    }

    // The whole ladder, from one rung and one step. Writing this as
    // `Shapes(small = …, medium = …)` — which this page recommended for a
    // while — leaves `extraSmall` at the default 10dp, so the scale runs
    // 10, 2, 4, 28, 34 and the *extra small* corner is larger than the two
    // after it. A ladder has to be set as a ladder.
    val shapes = kontourShapes(extraSmall = 2.dp, step = 2.dp, smoothing = 0f)
}

@Composable
fun OceanApp(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    KontourTheme(
        darkTheme = dark,
        colours = OceanTheme.colours(dark),
        shapes = OceanTheme.shapes,
        content = content,
    )
}
```

<!--/compose-->

<!--svelte-->

In Svelte a theme is the props of a `KontourTheme`: a `colours` with a `light`
and a `dark`, and whichever of `typography`, `shapes`, `spacing`, `elevation`,
`motion`, `sizing` and `componentDefaults` it changes. Everything left out keeps
the default. Put it in a component of your own, as in [changing the
accent](#overriding), and use that in the root layout.

<!--/svelte-->

**Verify its contrast**, with the check the built-in schemes are held to:

```kotlin
@Test
fun theOceanSchemeIsReadable() {
    for (dark in listOf(false, true)) {
        val failures = contrastFailures(OceanTheme.colours(dark), ContrastLevel.Standard)
        assertTrue(failures.isEmpty(), "Ocean, dark=$dark: $failures")
    }
}
```

<!--sample:ThemingContrast-->
```ts
import { contrastFailures, darkColours, type ColourScheme } from '@kontour-labs/ui';

const oceanDark: ColourScheme = {
	...darkColours,
	accent: { solid: '#4FC3F7', onSolid: '#002E3F', container: '#0A2A38', onContainer: '#B3E5FC', border: '#17495E' },
	brand: '#4FC3F7',
	focusRing: '#4FC3F7',
};

it('is readable', () => {
	expect(contrastFailures(oceanDark, 'standard')).toEqual([]);
});
```

`contrastFailures` walks every foreground/background pairing a component is
allowed to produce and returns the ones that miss, each naming the token and the
number it needed. Don't judge contrast by eye: three of the values first
proposed for the built-in schemes looked fine and failed by a tenth of a point.

The built-in schemes run this on every build. A scheme of your own does not,
until you write the test above.

**A role added to the scheme is not checked automatically.** The pairings are
written by hand, because nothing can infer which ground a new token is drawn on
or whether it is text.

Remember that `brand` and `accent` are separate. `brand` may be any brand colour
at all, including one that fails contrast, because it is only ever decoration.
`accent` must be readable. If your brand colour happens to be dark enough, set
both to it.

---

## Contrast tiers

<!--compose-->

`kontourColourScheme(dark, contrast)` picks between the four built-in schemes.
For a high-contrast tier in a custom theme, author a second scheme and select on
`ContrastLevel` the same way. `platformPrefersHighContrast()` says which tier to
build, and is the function `KontourTheme` uses for its own default.

If you do not author one, pass your single scheme regardless of tier. Users who
asked for high contrast will then get standard contrast, so make that choice
knowingly.

**To author one, start from the built-in tier and check the result.**
`highContrastLightColourScheme` and `highContrastDarkColourScheme` take every
token, each defaulted to the value the AAA ratio demands. So a brand overrides
what it owns and inherits forty tuned greys, washes and status tones:

```kotlin
val enhanced = highContrastDarkColourScheme(
    background = Color(0xFF0A0A0B),
    accent = myEnhancedAccent,
)
```

If you override a ground, the ratio is yours to keep. One call tells you whether
you did:

```kotlin
@Test
fun myEnhancedTierIsEnhanced() {
    assertEquals(emptyList(), contrastFailures(enhanced, ContrastLevel.High))
}
```

The factory does not run that for you. A palette that lands at 6.9:1 instead of
7 should not crash the app, least of all only for the people who have the
high-contrast setting switched on.

<!--/compose-->

<!--svelte-->

In Svelte the reader's contrast is decided in CSS, over the four built-in
schemes. **The colours you give are used at both tiers**, over whichever scheme
is showing, so check them at both. At the high tier that is over
`highContrastLightColours` and `highContrastDarkColours`:

```ts
contrastFailures({ ...highContrastLightColours, accent }, 'high');
```

A colour that falls short leaves a reader who asked for high contrast with less
than they asked for. Choose colours that reach it, which a dark accent on white
mostly does.

<!--/svelte-->

---

<!--compose-->

## The generator, later

`ColourScheme` is a plain `@Immutable data class`, built by *factory functions*
as well as by its constructor. That is deliberate.

Today the factories are hand-authored:

```kotlin
fun lightColourScheme(…): ColourScheme              // every token
fun darkColourScheme(…): ColourScheme               // every token
fun highContrastLightColourScheme(…): ColourScheme  // every token, AAA defaults
fun highContrastDarkColourScheme(…): ColourScheme   // every token, AAA defaults
```

The high-contrast pair takes every token too. At AAA the default grounds are
pure white or pure black, the content is its opposite, and the greys are the
lightest values that still clear 7:1. When the pair took only three parameters
(accent, brand, focus ring), a product whose ground is neither pure white nor
pure black had no enhanced tier at all, because it could not keep its ground and
take the forty tuned values with it.

What has to be guaranteed is a ratio, so check the ratio, with
`contrastFailures` above.

Deriving a full palette from a single seed colour, for user-selectable accents
or Android's wallpaper-derived colours, means adding one more factory:

```kotlin
fun generatedColorScheme(seed: Color, dark: Boolean, contrast: ContrastLevel): ColourScheme
```

Nothing else changes, because no component knows where its `ColourScheme` came
from. That is why components are forbidden from touching `Palette` directly. The
ban is on *components*, not on you: `Palette` is public, so an app that wants to
change one colour can keep the other twenty-eight and need not start from raw
hex.

The generator is not built yet. It will need to satisfy the same contrast suite
as the static schemes, which is the hard part and the reason it was deferred.

<!--/compose-->
