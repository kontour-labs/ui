# `FloatingActionButton`

<!--sample:FloatingActionButtonBasics-->
```kotlin
FloatingActionButton(icon = Tabler.Outline.Plus, contentDescription = "Add favourite", onClick = { add() })
```

<!--sample:FloatingActionButtonBasics-->
```svelte
<script lang="ts">
	import { FloatingActionButton } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';
</script>

<FloatingActionButton icon={IconPlus} aria-label="Add favourite" onclick={add} />
```

Use one per screen. It is for the one action the screen exists for, and a second one
competes with it.

---

## Accessibility

<!--compose-->
`contentDescription` is required and is the button's name. A FAB is an icon with
no label, so nothing else supplies one.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` is required and is the button's name. A FAB is an icon with
no label, so nothing else supplies one.
<!--/svelte-->

An `ExtendedFloatingActionButton` has that one name whether it is open or has
collapsed to an icon. So the label can be terse, "Start", while the name says the
whole thing, "Start trip to Perth Station". The name of a control must not change
because the layout did.

<!--compose-->
Before 0.4.2 it did change: the open button was named by its label and the collapsed
one by its description.
<!--/compose-->

A FAB floats over the content, so it can cover it. `Scaffold` allows for that in the
padding it hands out. If you position a FAB by hand over a scrolling list, give the
list the same bottom padding, or the last row stays under the button.

At high contrast a disabled FAB takes an edge, because it has no shadow and its fill
is only 1.13:1 from the page. An enabled one takes its colours from the enhanced
scheme and has no edge unless you pass `border`. The focus ring is drawn thicker.

Under reduced motion a press keeps its tonal wash and loses the shrink.
`ExtendedFloatingActionButton` takes its collapsed or expanded width at once, and
its label fades.
