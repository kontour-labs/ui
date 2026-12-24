# `Modifier.transformGesture`

*Also on this page: `Modifier.magnifyGesture`, `Modifier.rotateGesture`, `TransformGestureValue`, `GesturePhase`, `GestureDevice`.*

**A pinch, a twist and a two-finger pan, from a touchscreen or a trackpad, on every
platform.** It is SwiftUI's `MagnifyGesture` and `RotateGesture` together. It reports the
totals since the gesture began and the change since the last report.

<!--sample:TransformGestureBasics-->
```kotlin
var scale by remember { mutableFloatStateOf(1f) }
var angle by remember { mutableFloatStateOf(0f) }
var moved by remember { mutableStateOf(Offset.Zero) }
Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.sm)) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(Theme.shapes.container)
            // On the frame, which holds still: on the map itself, the
            // gesture's anchor would move with what it moves.
            .transformGesture { change ->
                scale = (scale * change.magnificationChange).coerceIn(1f, 8f)
                angle += change.rotationChange
                moved += change.translationChange
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = angle
                    translationX = moved.x
                    translationY = moved.y
                },
        ) { RouteMap() }
    }
    // A pinch is not something everyone can make, and a screen reader takes
    // two fingers for its own: the same zoom, and a way back, from buttons.
    Row(horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        IconButton(
            icon = Tabler.Outline.ZoomOut,
            contentDescription = Theme.strings.zoomOut,
            onClick = { scale = (scale / 1.5f).coerceAtLeast(1f) },
            enabled = scale > 1f,
        )
        IconButton(
            icon = Tabler.Outline.ZoomIn,
            contentDescription = Theme.strings.zoomIn,
            onClick = { scale = (scale * 1.5f).coerceAtMost(8f) },
            enabled = scale < 8f,
        )
        Button(onClick = { scale = 1f; angle = 0f; moved = Offset.Zero }, variant = ButtonVariant.Secondary) { +"Reset the map" }
    }
}
```

<!--sample:TransformGestureBasics-->
```svelte
<script lang="ts">
	import { Button, IconButton, transformGesture, useTheme } from '@kontour-labs/ui';
	import { IconZoomIn, IconZoomOut } from '@tabler/icons-svelte-runes';

	const theme = useTheme();
	let scale = $state(1);
	let angle = $state(0);
	let moved = $state({ x: 0, y: 0 });
	const zoomTo = (to: number) => (scale = Math.min(8, Math.max(1, to)));
</script>

<!-- On the frame, which holds still: on the map itself, the gesture's anchor
	would move with what it moves. -->
<div
	class="frame"
	{@attach transformGesture({
		onChanged: (change) => {
			zoomTo(scale * change.magnificationChange);
			angle += change.rotationChange;
			moved.x += change.translationChange.x;
			moved.y += change.translationChange.y;
		},
	})}
>
	<div style:transform="translate({moved.x}px, {moved.y}px) scale({scale}) rotate({angle}deg)"><RouteMap /></div>
</div>
<!-- A pinch is not something everyone can make, and a screen reader takes two
	fingers for its own: the same zoom, and a way back, from buttons. -->
<IconButton icon={IconZoomOut} aria-label={theme.strings.zoomOut} disabled={scale <= 1} onclick={() => zoomTo(scale / 1.5)} />
<IconButton icon={IconZoomIn} aria-label={theme.strings.zoomIn} disabled={scale >= 8} onclick={() => zoomTo(scale * 1.5)} />
<Button variant="secondary" onclick={() => ((scale = 1), (angle = 0), (moved = { x: 0, y: 0 }))}>Reset the map</Button>

<style>
	.frame {
		height: 240px;
		overflow: clip;
		border-radius: var(--k-shape-container);
	}
</style>
```

<!--compose-->
**Why not Compose's own.** `detectTransformGestures` answers only fingers on a screen, and
`Modifier.transformable` adds an Android touchpad and a scroll with Ctrl held. Neither
hears a Mac's trackpad, an iPad's or Safari's: the platform reports their pinch apart from
the pointer, and Compose does not listen for it. This modifier does.
<!--/compose-->

<!--svelte-->
In Svelte it is an attachment. A browser tells a page of a pinch in three ways: as
fingers on the screen, as a scroll with Ctrl held, and, in Safari, as events of its own.
This hears all three, counts none of them twice, and keeps the browser from zooming the
page meanwhile. One finger still scrolls it.
<!--/svelte-->

| | Pinch | Twist | Two-finger pan |
|---|---|---|---|
| A touchscreen, anywhere | ✓ | ✓ | ✓ |
| A Mac's trackpad, desktop | ✓ | ✓ | scrolls |
| A trackpad in Chrome, Edge or Firefox, or on Windows | ✓, sent as Ctrl and scroll | | scrolls |
| A trackpad in Safari | ✓ | ✓ | scrolls |
| An iPad's trackpad or Magic Keyboard | ✓ | ✓ | scrolls |
| An Android touchpad, Android 14 and up | ✓ | | scrolls |
| A mouse's wheel with Ctrl held | ✓ | | |

A trackpad's two-finger pan stays a scroll, as it is everywhere else. **`scrollPans` has it
move the content instead**, as a drawing app's canvas does. It is off unless you ask,
because a reader scrolling down a page would be stopped by a map that took their scroll.
Turn it on for a map or a canvas that has the window to itself. No platform tells a
trackpad's scroll from a mouse's wheel, so a wheel moves the content too. With Ctrl held it
still zooms, and a list inside the frame still scrolls, until it is at its end.

One finger is left to
whatever is under it: a tap, a drag, a list. Where a platform has no twist, as Windows
and Chrome do not, there is none to report.

**What it reports.** `onChanged` is called from the first change, whose `phase` is the
gesture's beginning, then for each one after it. `onEnded` is called once the fingers lift, or once a scroll
has stopped for a quarter of a second. Each value has:

| | |
|---|---|
| `magnification`, `rotation`, `translation` | The totals since the gesture began: set a view from them |
| `magnificationChange`, `rotationChange`, `translationChange` | Since the last report: move a view by them |
| `anchor` | Where it is centred, in the element's own pixels: the fingers' middle, or the pointer |
| `device` | What made it: a touch, a trackpad or a wheel, which any scroll is |

Rotation is in degrees, clockwise. **Put it on the frame, not on what it moves.** The anchor
and the pan are in its own pixels, so on the thing being scaled they move with it.

**One at a time.** `magnifyGesture` is a pinch alone and `rotateGesture` a twist alone, as
SwiftUI's are. `magnifies`, `rotates` and `pans` switch the parts of `transformGesture`, and `scrollPans` does nothing with `pans` off. A
gesture made only of what is switched off is left to what is under it, so a pinch-only
map inside a twistable card hands the twist on. Where one is inside another, the innermost under
the fingers or the pointer takes it.

<!--compose-->
**On a Mac's desktop, the app lets it in.** A trackpad's pinch and twist reach
Java only through `com.apple.eawt.event`, which the JDK does not export. Add to
the desktop app's `build.gradle.kts`:

```kotlin
compose.desktop {
    application {
        jvmArgs += "--add-exports=java.desktop/com.apple.eawt.event=ALL-UNNAMED"
    }
}
```

Without it, a pinch on the trackpad is not heard. Nothing else changes: a touchscreen and
Ctrl with the wheel still work.
<!--/compose-->

**Not yet:**

- A trackpad's two-finger double tap (a Mac's smart zoom), which no platform hands an app
  outside Safari's own pages.
- A phase for a trackpad's two-finger scroll, which only Android reports.

## Accessibility

A pinch and a twist are sustained gestures with two fingers. Not everyone can make them, and a
screen reader turns two fingers into its own commands. It tells a screen reader nothing of its
own, because what a pinch changes is the app's. So give zoom a pair of buttons, with
the theme's `zoomIn` and `zoomOut` strings for their labels, as the sample does. A reset alone is
not enough, because it only undoes a zoom that needed a pinch to make. Say the scale in the
content's description where it matters.

Reduced motion changes nothing, because nothing moves on its own: what moves is the app's,
under the fingers. High contrast changes nothing either, because it draws nothing.
