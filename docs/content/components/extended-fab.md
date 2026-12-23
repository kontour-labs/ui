# `ExtendedFloatingActionButton`

<!--sample:ExtendedFloatingActionButtonCollapsing-->
```kotlin
// Derived: the screen recomposes when the answer changes, not on every row
// the list scrolls past.
val atTop by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }
ExtendedFloatingActionButton(
    icon = Tabler.Outline.Navigation,
    contentDescription = "Start trip to Perth Station",
    expanded = atTop,
    onClick = { start() },
) {
    +"Start"
}
```

<!--sample:ExtendedFloatingActionButtonCollapsing-->
```svelte
<script lang="ts">
	import { ExtendedFloatingActionButton } from '@kontour-labs/ui';
	import { IconNavigation } from '@tabler/icons-svelte-runes';

	let scrollY = $state(0);
</script>

<svelte:window bind:scrollY />

<ExtendedFloatingActionButton
	icon={IconNavigation}
	aria-label="Start trip to Perth Station"
	expanded={scrollY <= 0}
	onclick={start}
>
	Start
</ExtendedFloatingActionButton>
```

It animates its width, so the icon stays put and the label slides out from behind it.
Cross-fading between two components would make the icon appear to jump sideways.
`NavRail` does the same when it expands.

The accessible name is separate from the label, because a short label may not say
enough when it is read out: "Start" on screen, "Start trip to Perth Station" for a
screen reader.

---

## Accessibility

<!--compose-->
`contentDescription` is the accessible name whether the label is out or not, so
the control isn't called one name at the top of a list and another after the user
has scrolled. Have it start with the label's own words, so that somebody who speaks
to their device can ask for what they see.
<!--/compose-->

<!--svelte-->
In Svelte the `aria-label` is the accessible name whether the label is out or not,
so the control isn't called one name at the top of a list and another after the
user has scrolled. Have it start with the label's own words, so that somebody who
speaks to their computer can ask for what they see.
<!--/svelte-->

The caller drives the collapse, through `expanded`, so it can be tied to something
other than scroll. Whatever drives it, the name has to stay the same.

It floats over content. Anything scrolling underneath needs bottom padding to match,
or its last row can never be read.

At high contrast an enabled button keeps its filled `primary` ground and takes a
thicker focus ring. A disabled one is a flat fill with no shadow, so it takes an edge
in the scheme's `outline`.

Under reduced motion the button takes its collapsed or expanded width at once and the
label fades. A press does not shrink the button, and the tonal wash remains.
