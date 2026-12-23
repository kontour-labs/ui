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
`contentDescription` is **required and non-null**. There is no visible text to
fall back on, so an icon button without one is a control a screen-reader user
cannot identify. If the icon is genuinely decorative, it is not a button.
<!--/compose-->

<!--svelte-->
In Svelte `aria-label` is **required**: leaving it out is a type error. There is
no visible text to fall back on, so an icon button without one is a control a
screen-reader user cannot identify. If the icon is genuinely decorative, it is not
a button. With an `href` it is a link, as a [`Button`](button.md) is.
<!--/svelte-->

`rotation` animates, which is what makes a disclosure chevron read as the same
arrow turning rather than two different glyphs swapping.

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
parameters when it is not.

**It is as tall as a `Button` of the same size.** The box is the control height
— 28, 36, 44, 52, 60dp — and the padding round the glyph is whatever is left
over. It used to be `iconSize + iconOnlyPadding * 2`, which is a second way of
saying how tall a control is, and it disagreed with the first at three of the
five sizes. That made every `ButtonGroup` mixing an icon action with a labelled
one ragged, and the trailing half of a [`SplitButton`](split-button.md) 4dp
short of the half beside it. The two are held together by a check now, so a
row of mixed actions lines up.

---

## Accessibility

<!--compose-->
`contentDescription` is the button's **name**, not a tooltip, and there is no
default — an icon button with nothing else in it has no other source of one.

`IconToggleButton` reports `Role.Checkbox` and a `stateDescription`, so what is
announced is "Favourite, on" rather than a button that gives no clue which way it
is set. `stateDescription` is overridable for the cases where on/off is the wrong
vocabulary — "muted"/"unmuted" reads better than "on"/"off".

The touch target is `Theme.sizing.minTouchTarget` regardless of the icon size, so
a small icon button is still a full-size target. That is enforced by a modifier
rather than by remembering, and asserted by the contract suite.
<!--/compose-->

<!--svelte-->
In Svelte the `aria-label` is the button's **name**, not a tooltip, and there is
no default. For a tooltip as well, there is [`tooltip()`](tooltip.md).

An `IconToggleButton` is a checkbox to a screen reader, so its state is announced
with its name.

The touch target is at least the theme's `minTouchTarget` whatever the size of the
icon, so a small icon button is still a full-size target to a finger.
<!--/svelte-->

At high contrast a ghost icon button — the default — gains a ring in its own
content colour, drawn at the tier's thicker strong border, and a disabled one of
any variant gains one in `outline`. A checked `IconToggleButton` keeps its accent
tint and is edged in the accent, as every selection is at this tier; a struck
one stays a ghost and takes the ghost's ring, and its slash thickens with the
tier's strong border. The focus ring thickens too.

Under reduced motion a press keeps its tonal wash and loses its shrink,
`rotation` turns without overshooting, and a toggle's slash is drawn across in
`fast` rather than `default`. The cross-fade between `icon` and `checkedIcon`
still grows the new glyph from 70% inside the button, at every setting.
