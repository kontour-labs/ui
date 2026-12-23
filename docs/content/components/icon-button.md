# `IconButton`

<!--sample:IconButtonBasics-->
```kotlin
IconButton(icon = Tabler.Outline.X, contentDescription = "Close", onClick = { dismiss() })
```

<!--sample:IconButtonBasics-->
```svelte
<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconX } from '@tabler/icons-svelte-runes';
</script>

<IconButton icon={IconX} aria-label="Close" onclick={dismiss} />
```

<!--compose-->
`contentDescription` is **required and non-null**. An icon button has no visible text
to fall back on, so without one a screen-reader user cannot tell what it is. If the
icon is only decoration, it is not a button.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` is **required**: leaving it out is a type error. An icon button
has no visible text to fall back on, so without one a screen-reader user cannot tell
what it is. If the icon is only decoration, it is not a button. With an `href` it is a
link, as a [`Button`](button.md) is.
<!--/svelte-->

`rotation` animates, so a disclosure chevron looks like one arrow turning and not two
glyphs swapping.

<!--sample:IconButtonRotation-->
```kotlin
var expanded by remember { mutableStateOf(false) }

IconButton(
    icon = Tabler.Outline.ChevronDown,
    contentDescription = if (expanded) "Collapse" else "Expand",
    onClick = { expanded = !expanded },
    rotation = if (expanded) 180f else 0f,
)
```

<!--sample:IconButtonRotation-->
```svelte
<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconChevronDown } from '@tabler/icons-svelte-runes';

	let expanded = $state(false);
</script>

<IconButton
	icon={IconChevronDown}
	aria-label={expanded ? 'Collapse' : 'Expand'}
	onclick={() => (expanded = !expanded)}
	rotation={expanded ? 180 : 0}
/>
```

It defaults to `ButtonVariant.Ghost` and the theme's `pill` shape, because an icon
button is nearly always a low-weight action inside something else. Both are
parameters, for when it isn't.

**It is as tall as a `Button` of the same size.** The box is the control height (28,
36, 44, 52 or 60dp), and the padding round the glyph is whatever is left over. So a
`ButtonGroup` that mixes icon actions with labelled ones lines up, and so do the two
halves of a [`SplitButton`](split-button.md). A check holds the two heights together.

---

## Accessibility

<!--compose-->
`contentDescription` is the button's **name**, not a tooltip. There is no default,
because nothing else in an icon button could supply one.

`IconToggleButton` reports `Role.Checkbox` and a `stateDescription`, so a screen
reader says "Favourite, on" and the reader knows which way it is set. Override
`stateDescription` where on and off are the wrong words: "muted"/"unmuted" reads
better than "on"/"off".

The touch target is `Theme.sizing.minTouchTarget` whatever the size of the icon, so a
small icon button is still a full-size target. A modifier enforces that, and the
contract suite asserts it.
<!--/compose-->

<!--svelte-->
In Svelte the `aria-label` is the button's **name**, not a tooltip, and there is
no default. For a tooltip as well, there is [`tooltip()`](tooltip.md).

An `IconToggleButton` is a checkbox to a screen reader, so its state is announced
with its name.

The touch target is at least the theme's `minTouchTarget` whatever the size of the
icon, so a small icon button is still a full-size target to a finger.
<!--/svelte-->

At high contrast a ghost icon button, which is the default, gains a ring in its own
content colour, drawn at the tier's thicker strong border. A disabled one of any
variant gains a ring in `outline`. A checked `IconToggleButton` keeps its accent tint
and is edged in the accent, as every selection is at this tier. A struck one stays a
ghost and takes the ghost's ring, and its slash thickens with the tier's strong
border. The focus ring thickens too.

Under reduced motion a press keeps its tonal wash and loses its shrink, `rotation`
turns without overshooting, and a toggle's slash is drawn across in `fast` instead of
`default`. The cross-fade between `icon` and `checkedIcon` still grows the new glyph
from 70% inside the button, at every setting.
