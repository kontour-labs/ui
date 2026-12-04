# `Modifier.transformGesture`

*Also on this page: `Modifier.magnifyGesture`, `Modifier.rotateGesture`, `TransformGestureValue`, `GesturePhase`, `GestureDevice`.*

**A pinch, a twist and a two-finger pan, from a touchscreen or a trackpad, on
every platform.** SwiftUI's `MagnifyGesture` and `RotateGesture` together, with
the totals since the gesture began and the change since the last report. Asked
for for 0.5.7 as *"proper support for multi-touch gestures on trackpads,
including mac, windows, ipad magic keyboards, android tablets"*.

<!--sample:TransformGestureBasics-->
```kotlin
var scale by remember { mutableFloatStateOf(1f) }
var angle by remember { mutableFloatStateOf(0f) }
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
            },
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = angle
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
        Button(onClick = { scale = 1f; angle = 0f }, variant = ButtonVariant.Secondary) { +"Reset the map" }
    }
}
```

**Why not Compose's own.** `detectTransformGestures` answers fingers on a
screen and nothing else, and `Modifier.transformable` adds an Android touchpad
and a scroll with Ctrl held. A Mac's trackpad, an iPad's and Safari's never
reach either: the platform reports their pinch apart from the pointer, and
Compose does not listen. This does.

| | Pinch | Twist | Two-finger pan |
|---|---|---|---|
| A touchscreen, anywhere | ✓ | ✓ | ✓ |
| A Mac's trackpad, desktop | ✓ | ✓ | scrolls |
| A trackpad in Chrome, Edge or Firefox, or on Windows | ✓, sent as Ctrl and scroll | | scrolls |
| A trackpad in Safari | ✓ | ✓ | scrolls |
| An iPad's trackpad or Magic Keyboard | ✓ | ✓ | scrolls |
| An Android touchpad, Android 14 and up | ✓ | | scrolls |
| A mouse's wheel with Ctrl held | ✓ | | |

A trackpad's two-finger pan stays a scroll, as it is everywhere else, and one
finger is left to whatever is under the node: a tap, a drag, a list. Where a
platform has no twist, as Windows and Chrome do not, there is none to report.

**What it reports.** `onChanged` from the first change, whose `phase` is
`Began`, then `Changed`; `onEnded` once the fingers lift, or once a scroll
with Ctrl held has stopped for a quarter of a second. Each value has:

| | |
|---|---|
| `magnification`, `rotation`, `translation` | The totals since the gesture began: set a view from them |
| `magnificationChange`, `rotationChange`, `translationChange` | Since the last report: move a view by them |
| `anchor` | Where it is centred, in the node's pixels: the fingers' middle, or the pointer |
| `device` | `Touch`, `Trackpad` or `Wheel` |

Rotation is in degrees, clockwise. **Put it on the frame, not on what it
moves:** the anchor and the pan are in the node's own pixels, so on the thing
being scaled they move with it.

**One at a time.** `magnifyGesture` is a pinch alone and `rotateGesture` a twist
alone, as SwiftUI's are; `magnifies`, `rotates` and `pans` switch the parts of
`transformGesture`. A gesture made only of what is switched off is left to what
is under the node, so a pinch-only map inside a twistable card hands the twist
on. Where nodes are nested, the innermost under the fingers or the pointer
takes it.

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

Without it, a pinch on the trackpad is not heard, and nothing else changes: a
touchscreen and Ctrl with the wheel still work.

**Not yet:** a trackpad's two-finger double tap (a Mac's smart zoom), which no
platform hands an app outside Safari's own pages; and a phase for a trackpad's
two-finger scroll, which only Android reports.

## Accessibility

A pinch and a twist are sustained gestures with two fingers, which not everyone
can make, and a screen reader turns two fingers into its own commands. The
modifier adds no semantics of its own, because what a pinch changes is the
app's: give zoom a pair of buttons, with `Theme.strings.zoomIn` and `zoomOut`
for their labels, as the sample does. A reset alone is not enough: it undoes a
zoom that only a pinch could make. Say the scale in the content's description
where it matters. Nothing moves on its
own, so reduced motion changes nothing: what moves is the app's, under the
fingers. It draws nothing either, so neither does the high-contrast tier.
