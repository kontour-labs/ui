# `IconToggleButton`

Unchecked, this is pixel-for-pixel an [`IconButton`](icon-button.md) — not close
to one, the same drawing. The accent ground it takes when checked is the entire
visible difference between the two components.

<!--sample:IconToggleButtonBasics-->
```kotlin
var favourite by remember { mutableStateOf(false) }

IconToggleButton(
    icon = Tabler.Outline.Star,
    contentDescription = "Favourite",
    checked = favourite,
    onCheckedChange = { favourite = it },
)
```

<!--sample:IconToggleButtonBasics-->
```svelte
<script lang="ts">
	import { IconToggleButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';

	let favourite = $state(false);
</script>

<IconToggleButton icon={IconStar} aria-label="Favourite" bind:checked={favourite} />
```

It is announced as a checkbox, not a switch. It reads as one — a star that is
on or off — but a switch describes the sliding control, and a screen reader that
says "switch" for a star describes a widget that is not on screen.

<!--compose-->
The role is `Role.Checkbox`. The contract suite found this component announcing
`Role.Switch` from a wrapper `Box` around an `IconButton` that announced
`Role.Button`: a switch containing a button, and the wrong role either way.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<input type="checkbox">`, so with a `name` it is sent with
its form, and it works before the page's JavaScript has loaded.
<!--/svelte-->

**Reach for `SelectionRow` with a `Switch` instead** when the thing being toggled
deserves a written label. An icon toggle is for a dense row of actions where the
glyph is the whole affordance.

---

## Accessibility

<!--compose-->
`Role.Checkbox` with a `stateDescription`, so what is announced is "Favourite,
on" rather than a button giving no clue which way it is set. That is the whole
difference from [`IconButton`](icon-button.md), which is `Role.Button` and has no
state.

`stateDescription` is overridable for the cases where on and off are the wrong
words — "muted" and "unmuted" read better, and "playing" and "paused" better
still.
<!--/compose-->

<!--svelte-->
In Svelte a screen reader says the name and whether it is checked, in its own
words. `stateDescription` is read after those and not in place of them, so give one
that adds something: "Showing live vehicles".
<!--/svelte-->

The accessible name says what the control is and must not change with the state: a
button called "Mute" that becomes "Unmute" is two controls to anyone navigating
by name.

At high contrast it has an edge in both states, as a ghost
[`IconButton`](icon-button.md) does: in the glyph's colour while unchecked or
struck through, and in the accent round the accent ground while checked, as
every selection is edged at this tier. That edge, the focus ring and a
`strikethrough` slash — drawn at the strong border's weight — are all thicker.

Under reduced motion a press does not shrink the button, and a `strikethrough`
slash draws across at `fast`. The swap to `checkedIcon` is the same short
cross-fade at every setting, the new glyph growing in from 70% inside the
button's own box.
