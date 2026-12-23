# `WindowSizeClass`

*Also on this page: `WindowWidthClass`, `WindowHeightClass`, `WindowSizeClassProvider`, `WindowAdaptiveInfo`.*

What size of window the content is in, in buckets rather than pixels.

<!--sample:WindowSizeClassBasics-->
```kotlin
// The class of the *container*, not of the device: a pane 380dp wide inside
// a 1400dp window is Compact, and a layout that asked the window would put
// a two-column grid in it.
if (windowSizeClass.width.hasRoomBeside) {
    Row { Screen() }
} else {
    Column { Screen() }
}

// Provide a fresh one wherever a subtree gets its own width.
WindowSizeClassProvider {
    if (windowSizeClass.width == WindowWidthClass.Compact) Screen() else Screen()
}
```

<!--sample:WindowSizeClassBasics-->
```svelte
<script lang="ts">
	import { hasRoomBeside, useWindowSizeClass, WindowSizeClassProvider } from '@kontour-labs/ui';
	import SizedPane from './SizedPane.svelte';

	const size = useWindowSizeClass();
</script>

<div style:display="flex" style:flex-direction={hasRoomBeside(size.current.width) ? 'row' : 'column'}>
	<!-- Provide a fresh one wherever a subtree gets its own width. It needs a height. -->
	<WindowSizeClassProvider style="flex: 1; height: 320px">
		<SizedPane />
	</WindowSizeClassProvider>
</div>
```

<!--sample:SizedPane-->
```svelte
<script lang="ts">
	import { Text, useWindowSizeClass } from '@kontour-labs/ui';

	// The class of the *container*, not of the device: this pane at 380px inside
	// a 1400px window is `compact`, and a layout that asked the window would put
	// a two-column grid in it.
	const size = useWindowSizeClass();
</script>

<Text>{size.current.width === 'compact' ? 'One column' : 'Two columns'}</Text>
```

`WindowWidthClass` is `Compact` under 600dp, `Medium` under 840, `Expanded`
under 1200 and `Large` above it. Comparing the width class yourself
works and is what most code does — but `hasRoomBeside` and
`hasRoomForTwoPanes` say the same thing in terms of the decision being made, and
a threshold written as a comparison is a threshold that drifts when somebody
moves it.

<!--compose-->
**Under `KontourTheme` it is the window's, with nothing to install.** The theme
reads the size of the window the app is in wherever nothing has measured a
region, so a 1440dp desktop window is `Large` from the root setup alone —
`KontourTheme { OverlayHost { … } }` — and a navigation suite there is a rail,
not a bottom bar. It used to default to a phone without a provider, which put
the bottom bar on a desktop. A class provided outright, even a phone's, is kept.
<!--/compose-->

<!--svelte-->
**In Svelte it is the window's wherever nothing has measured a region.** A page drawn on
the server doesn't know the window, so there it is a phone's until the page has opened.
Where CSS can decide a layout, let it, and nothing moves when the page opens.
<!--/svelte-->

**It is the size of the container, not the device.** `WindowSizeClassProvider`
measures the room it has, so nesting one inside a 360dp box reports
`Compact` on a desktop — which is how the catalog's adaptive demos sit in a frame
whose edge you drag, and change shape at the breakpoints as you do.

<!--compose-->
It measures with `BoxWithConstraints`.
<!--/compose-->

<!--svelte-->
In Svelte it is also a CSS container called `k-window`, so a stylesheet can ask with
`@container k-window (width >= 600px)`. It is an element of its own: give it a height.
<!--/svelte-->

<!--compose-->
**The dp values are outside `equals`, so they are the size at the last change of
shape.** Two classes in the same buckets are equal whatever their exact size, so
a window resized within one class does not recompose everything under it — and
the class you read is the one handed out when the window last crossed a
boundary. Its `widthDp` and `heightDp` are what the window measured then: grown
from 700dp to 880dp tall, still `Medium`, it says 700. Read the buckets to decide
a layout; measure the box yourself, with `BoxWithConstraints` or a layout's
constraints, when you need the room there is now.
<!--/compose-->

<!--svelte-->
**In Svelte `widthPx` and `heightPx` are the size at the last change of shape.** A
window resized within one class changes nothing that reads it, so grown from 700px to
880px tall, still `medium`, it says 700. Read the classes to decide a layout, and
measure the box yourself where you need the room there is now.
<!--/svelte-->

**`WindowAdaptiveInfo` adds the input to the size**, because the decisions are
rarely about one alone. `isPrecise` is true where there is a pointer to aim with,
and it governs what is cheap for a mouse and awkward for a thumb — the pane
scaffold's resize handle is 12dp under a mouse and a full touch target without
one. It does not govern *whether* there are two panes.

<!--compose-->
The input is learned from the first pointer event and assumed to be touch until then,
so a layout that waited on it would open every desktop window on one pane and reflow
at the first mouse movement.
<!--/compose-->

<!--svelte-->
In Svelte it is `useWindowAdaptiveInfo()`, and `isPrecise` is what the browser says of
the main pointer.
<!--/svelte-->

---

## Accessibility

Nothing here is announced, and that is the point worth stating: the size class
decides *layout*, and layout must not change what is reachable. A control that
exists on a desktop and vanishes on a phone is a control some users can never
reach, whatever the reason for hiding it.

The class describes the **container**, not the device. A pane 380dp wide inside a
1400dp window is `Compact`, and a layout that asked the window would put a
two-column grid into it — which at 200% text is a column of single words.

At high contrast nothing changes: the class is a measurement and draws nothing.

Under reduced motion nothing changes either, because nothing here moves. What a
layout does when the class changes is that layout's to answer for; the class
itself does not animate.
