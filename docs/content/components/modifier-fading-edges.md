# `Modifier.fadingEdges`

Fades the content at the edges of a scroller, to show that there is more.

**It erases the content and paints nothing over it.** A gradient of the background
colour would look wrong as soon as anything is behind the list, and over a map
something always is.

<!--compose-->
It uses `BlendMode.DstOut` in a layer of its own. The layer covers only the fade
strips, and only while there is something past that edge. The rest of the list is
drawn as it would be with no fade, so the fade does not make a long list slower to
scroll on a slow phone.
<!--/compose-->

<!--svelte-->
In Svelte it is an attachment on the element that scrolls, which gives it a CSS mask
while there is something past an edge, and none while there isn't. `orientation` says
which way the element scrolls, and `fadeLength` how long the fade is. A
[`scrollbar()`](scrollbar.md) on the same element is drawn beside it and not in it,
so the fade leaves the bar alone, whichever of the two you write first.
<!--/svelte-->

<!--sample:FadingEdgesBasics-->
```kotlin
val scroll = rememberScrollState()

// A hard edge at the top of a scrolling list reads as the end of the
// content. The fade says there is more, and it appears only on the side
// that has any.
Column(
    Modifier
        .fadingEdges(scroll, orientation = Orientation.Vertical)
        .verticalScroll(scroll),
) {
    Text("Departures")
}
```

<!--sample:FadingEdgesBasics-->
```svelte
<script lang="ts">
	import { fadingEdges, Text } from '@kontour-labs/ui';
</script>

<!-- A hard edge at the top of a scrolling list reads as the end of the content.
	The fade says there is more, and it appears only on the side that has any. -->
<div style="overflow-y: auto" {@attach fadingEdges({ orientation: 'vertical' })}>
	<Text>Departures</Text>
</div>
```

---

## Accessibility

The fade is purely visual. It says there is more content in that direction, and
only a sighted user gets that. So it does not replace the scroll container's own
semantics, and it must not be the only sign that a list continues. Where that
matters, have the list say how many items it has.

It adds no node to the accessibility tree.

At high contrast there is no fade, because no text fades at that tier. The list's
own edge and its scrollbar still say there is more.

The fade follows the scroll position and has no animation of its own, so
reduced motion changes nothing about it.
