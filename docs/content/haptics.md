# Haptics

The library's haptics are played by a module of their own.

<!--compose-->

It is `io.kontour:haptics`, and has no Compose in it — it plays effects, and nothing
about that needs a UI toolkit — so it comes with `:ui` and can be used without it:

```kotlin
dependencies {
    implementation("io.kontour:haptics:<version>")
}
```

<!--/compose-->

<!--svelte-->

In Svelte it is `@kontour-labs/haptics`, and has no Svelte in it. It comes with
`@kontour-labs/ui`, and can be used without it: `npm install @kontour-labs/haptics`.

<!--/svelte-->

The design system decides **which** effect each interaction gets — the intents, the
levels, the rate limit; see [the theming guide](theming.md#physical-feedback). This
module decides only **how a platform plays one**, and it reaches for the
platform's own tuned feedback first: what a phone's maker tuned for its own
actuator, and what Apple tuned for the Taptic Engine.

---

## Playing an effect

<!--compose-->

```kotlin
val haptics = Haptics(context, view)      // Android
val haptics = Haptics()                   // iOS, the desktop, the web

haptics.play(HapticEffect.Selection(fine = true))
haptics.play(HapticEffect.Impact(ImpactStyle.Soft, strength = 0.6f))
haptics.play(HapticEffect.Notification(NotificationType.Success))
```

Inside a Kontour app, `rememberHaptics()` is the player the theme plays through.

**Call it from the main thread.** Nothing waits, and **nothing limits the rate**:
a haptic a frame is a buzz on every platform, because each new one cuts off the
last, and deciding which of a stream to drop is a question of what the stream
is. `:ui`'s detents keep reports 80ms apart.

**`effect.scaled(factor)`** is the same effect at that share of its strength —
a texture that follows a finger's speed is one effect played at a strength of
the moment:

```kotlin
haptics.play(HapticEffect.LowTick(0.6f).scaled(speed))
```

<!--/compose-->

<!--svelte-->

<!--sample:HapticsEffects-->
```ts
import { HapticPattern, scaled, WebHaptics } from '@kontour-labs/haptics';

const haptics = new WebHaptics();

haptics.play({ kind: 'selection', fine: true });
haptics.play({ kind: 'impact', style: 'soft', strength: 0.6 });
haptics.play({ kind: 'notification', type: 'success' });

// The same effect at a share of its strength.
haptics.play(scaled({ kind: 'lowTick', strength: 0.6 }, 0.5));

// Primitives on a timeline, in milliseconds.
haptics.play(
	new HapticPattern([
		{ at: 0, kind: 'tick', strength: 0.5 },
		{ after: 60, kind: 'click', strength: 0.9 },
	]),
);

// Continuous, steered while it plays, and stopped.
const rumble = haptics.startRumble({ intensity: 0.15 });
rumble.update(0.45, 0.2);
rumble.stop();
```

In Svelte, inside an app with a theme, `useFeedback().haptics` is the player the theme
plays through. An effect is plain data, and lengths of time are milliseconds.

**Nothing limits the rate**: a haptic a frame is a buzz, because each new one cuts off
the last. The design system's own feedback keeps a stream of them 80ms apart.
`scaled(effect, factor)` is the same effect at that share of its strength, for one
that follows a finger's speed.

<!--/svelte-->

**`strength` is 0 to 1**, clamped when played: NaN and anything below 0 is 0,
anything above 1 is 1, and 0.001 or less plays nothing. At 1 a system effect is
the platform's own version; below it, softer, as far as the platform can say —
`capability.honoursStrength` says how far that is.

## The effects

Two families.

<!--compose-->

**Primitives** — `Tick`, `LowTick`, `Click`, `Thud`, `Spin`, `QuickRise`,
`SlowRise`, `QuickFall` — are Android's composition primitives by name, and the
only effects a pattern can hold.

**System effects** say what happened and let the platform play its own:

| Effect | Android, with primitives | Android, without | iOS | Web |
|---|---|---|---|---|
| `Selection(fine)` | `TICK` at a half, or 0.8 for a coarse step | `SEGMENT_FREQUENT_TICK` / `SEGMENT_TICK` from Android 14, the clock and context-click ticks before | the selection generator | 12–20ms |
| `Impact(style)` | `CLICK`, `THUD`, `LOW_TICK` or `TICK` by style | `VIRTUAL_KEY`, `LONG_PRESS` or the ticks by style | the impact generator, that style, at that strength | 10–36ms by style |
| `Notification(type)` | a rising pair; two `CLICK`s 140ms apart, the second a step lighter; or three even knocks | `CONFIRM` / `LONG_PRESS` then `VIRTUAL_KEY` 140ms later / `REJECT` | the notification generator | a short rhythm |
| `Toggle(on)` | `TICK` at a half on, `LOW_TICK` at 0.3 off | `TOGGLE_ON` / `TOGGLE_OFF` from Android 14 | a light impact on, a soft one off | 16–22ms / 10–14ms |
| `Threshold(activate)` | `CLICK` in, a light `TICK` back | `GESTURE_THRESHOLD_ACTIVATE` / `…_DEACTIVATE` from Android 14 | a rigid impact in, a soft one back | 18–24ms / 10–14ms |
| `LongPress`, `KeyPress` | `CLICK` | `LONG_PRESS`, `KEYBOARD_TAP` | a medium, a light impact | 26–32ms, 10–14ms |

A Mac's trackpad has three patterns — generic, alignment, level change — and
plays each effect as the nearest of them. Every strength here is a starting
point, set by feel: the catalog's **Haptics** page plays each one on a device.

<!--/compose-->

<!--svelte-->

In Svelte, the **primitives** are the kinds `tick`, `lowTick`, `click`, `thud`, `spin`,
`quickRise`, `slowRise` and `quickFall`, and are the only ones a pattern can hold. The
rest say what happened:

| Effect | In a browser that vibrates |
|---|---|
| `{ kind: 'selection', fine }` | 12–20ms |
| `{ kind: 'impact', style }` | 10–36ms by style: `light`, `medium`, `heavy`, `soft` or `rigid` |
| `{ kind: 'notification', type }` | a short rhythm: `success`, `warning` or `error` |
| `{ kind: 'toggle', on }` | 16–22ms on, 10–14ms off |
| `{ kind: 'threshold', activate }` | 18–24ms in, 10–14ms back |
| `{ kind: 'longPress' }`, `{ kind: 'keyPress' }` | 26–32ms, 10–14ms |

<!--/svelte-->

## Patterns and rumbles

<!--compose-->

A **pattern** is primitives on a timeline, played as *one* native pattern where
the platform has such a thing — an Android composition, a Core Haptics pattern, a
single vibrate array — so its timing is the platform's rather than a timer's:

```kotlin
haptics.play(
    hapticPattern {
        at(0.milliseconds, HapticEffect.Tick(0.5f))
        after(60.milliseconds, HapticEffect.Click(0.9f))
    },
)
```

A **rumble** is continuous, steered while it plays, and stopped:

```kotlin
val rumble = haptics.startRumble(intensity = 0.15f, sharpness = 0.2f)
rumble.update(intensity = 0.45f, sharpness = 0.2f)
rumble.stop()
```

It is a lease. Every `update` renews it, and one that runs out — ten seconds
unless told otherwise — stops the rumble, so a caller that forgets it leaves a
phone buzzing for that long at most. Sharpness is how buzzy rather than dull it
is, where a platform can say so: Core Haptics, and Android's envelopes from
Android 16. Elsewhere it is a vibration held at a strength, or a rapid run of the
lightest tick.

<!--/compose-->

<!--svelte-->

In Svelte, a **pattern** is primitives on a timeline, played as one vibration so that
its timing is the browser's rather than a timer's. A **rumble** goes on, steered while
it plays, until it is stopped. It is a lease: each `update` renews it, and one left
alone for ten seconds stops by itself. The example above has both.

<!--/svelte-->

## Per platform

<!--compose-->

**Android** plays through the richest route the phone allows.

- **Composition primitives**, from Android 11 on an actuator that reports them,
  at any strength. They are played as *touch feedback*, so the system's
  touch-vibration setting and intensity reach them; before Android 13, which has
  no way to say so, the module reads the setting itself.
- **The system's feedback constants**, through the `View` passed in, on a phone
  without primitives. They need no permission and are what such a phone is tuned
  for.
- **Predefined effects**, with no view.

The primitives need `android.permission.VIBRATE`, which the module's manifest
declares — a normal permission, granted at install and never prompted for. An
app that removes it (`tools:node="remove"`) gets the constants; a phone that
refuses a vibration for any other reason moves that player to them for good.

**iOS** plays one-offs through UIKit's feedback generators — Apple's own, which
follow the system's haptics switch — and uses Core Haptics only for the swells,
patterns and rumbles UIKit has no word for. Generators are kept for a burst of
haptics and made afresh after a pause of a second and a half, and let go when
the app comes back to the foreground: holding one for the life of the process
was reported to leave a phone silent until the app was reopened. There is one
engine for the process, started when first needed and again whenever the
system stopped it, and made again from scratch if the system resets it or it
will not start. An iPad has no Taptic Engine and plays nothing. A static
framework may need `-framework CoreHaptics` in the app's linker flags.

`Haptics(route = …)` pins another way of playing one-offs — the old
process-long generators, generators attached to a view (iOS 17.5), or Core
Haptics taps with no UIKit at all — for comparing on a phone, not for an app to
choose.

<!--/compose-->

**The web** has the Vibration API where there is one: Chrome and Firefox on
Android. Safari has none on any device. It has no strength, only length, so a
softer effect is a shorter one; a browser ignores it until the reader has
touched the page; and a desktop browser may report it and have no motor.

<!--compose-->

**The desktop** has a Mac's Force Touch trackpad, reached through Java's
foreign-function API on Java 22 or later, and nothing on Windows or Linux. The
trackpad plays only while a finger is on it — which, moving the pointer, it is,
so the components' haptics never play for a pointer only passing over something
(see [theming](theming.md#what-the-library-buzzes-for)). Run the app with
`--enable-native-access=ALL-UNNAMED` to keep Java from warning about the native
call, and keep `io.kontour.haptics.MacTrackpadFfm` in a minified build — the jar
ships the ProGuard rule for it.

## What a device can do

`haptics.capability.richness` says how rich its haptics are (`None`, `Basic`, `Rich`),
whether strength is felt finely, what a rumble is (`None`, `Pulsed`,
`Continuous`), and — in `details` — which route was taken and why, for a person
reading it.

<!--/compose-->

<!--svelte-->

In Svelte, `WebHaptics` is the player for all of this, and `haptics.capability` says
what it found: how rich it is, whether strength is felt, what a rumble is, and in
`details` why.

<!--/svelte-->

## Testing

`RecordingHaptics` plays nothing and writes down what it was asked, in order.

<!--compose-->

Provide it as `LocalHaptics` above a `KontourTheme` to read back what a gesture
played rather than which intent it asked for:

```kotlin
val player = RecordingHaptics()
CompositionLocalProvider(LocalHaptics provides player) {
    KontourTheme { Screen() }
}
// …
assertEquals(listOf(HapticRecord.Played(FeedbackIntent.ToggleOn.defaultEffect)), player.records)
```

`Haptics.None` plays nothing and never fails, for screenshots and previews.

<!--/compose-->

<!--svelte-->

In Svelte, give it to the theme:

<!--sample:HapticsRecorder-->
```svelte
<script lang="ts">
	import { RecordingHaptics } from '@kontour-labs/haptics';
	import { KontourTheme } from '@kontour-labs/ui';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
	const player = new RecordingHaptics();
</script>

<!-- `player.records` has what was asked for, in order. -->
<KontourTheme haptics={player}>{@render children()}</KontourTheme>
```

`noHaptics` plays nothing and never fails, for a picture of a page.

<!--/svelte-->

## When a haptic is not felt

No platform says whether a motor moved, so the question a trace answers is how
far a request got. Wrap the player in a `TracingHaptics` and every call is
counted by effect before the platform sees it.

<!--compose-->

`platformTrace` is what the
platform counted underneath, where it keeps one — on iOS, every generator made
and fired, every `prepare`, and the engine's starts, stops, resets and errors.

```kotlin
val traced = TracingHaptics(rememberHaptics())
CompositionLocalProvider(LocalHaptics provides traced) {
    KontourTheme { App() }
}
// On a diagnostics page:
Text(traced.trace.describe() + (traced.platformTrace?.describe() ?: ""))
```

<!--/compose-->

<!--svelte-->

In Svelte, `<KontourTheme haptics={player}>` with
`const player = new TracingHaptics(new WebHaptics())`, and `player.trace.describe()` on
a diagnostics page.

<!--/svelte-->

Read the counters before and after the haptics go quiet: the first that stops
rising is the layer that stopped.

<!--compose-->

The catalog's haptics page shows both, with
runs that replay a slider driven into its stop and quick taps through a
multi-select.

<!--/compose-->
