# `IconToggleButton`

An icon that is on or off. Unchecked, it is drawn exactly as an
[`IconButton`](icon-button.md). Checked, it takes an accent ground, and that is the
only visible difference between the two.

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

It is announced as a checkbox, not a switch. "Switch" describes a sliding control, and
there isn't one on screen: a star is on or off.

<!--compose-->
The role is `Role.Checkbox`, and the control is one node. A `Role.Switch` on a `Box`
round an `IconButton` would be announced as a switch containing a `Role.Button`.
<!--/compose-->

<!--svelte-->
In Svelte it is a real `<input type="checkbox">`, so with a `name` it is sent with
its form, and it works before the page's JavaScript has loaded.
<!--/svelte-->

**Use `SelectionRow` with a `Switch` instead** when the thing being toggled deserves a
written label. An icon toggle is for a dense row of actions where the glyph is all
there is.

---

## Accessibility

<!--compose-->
It is a `Role.Checkbox` with a `stateDescription`, so a screen reader says "Favourite,
on" and the reader knows which way it is set. An [`IconButton`](icon-button.md) is a
`Role.Button` and has no state.

Override `stateDescription` where on and off are the wrong words: "muted" and
"unmuted", or "playing" and "paused".
<!--/compose-->

<!--svelte-->
In Svelte a screen reader says the name and whether it is checked, in its own words.
`stateDescription` is read after those and not in place of them, so give one that adds
something: "Showing live vehicles".
<!--/svelte-->

The accessible name says what the control is and must not change with the state. A
button called "Mute" that becomes "Unmute" is two controls to anyone navigating by
name.

At high contrast it has an edge in both states, as a ghost
[`IconButton`](icon-button.md) does. The edge is in the glyph's colour while unchecked
or struck through. While checked it is in the accent, round the accent ground, as
every selection is edged at this tier. That edge, the focus ring and a `strikethrough`
slash (drawn at the strong border's weight) are all thicker.

Under reduced motion a press does not shrink the button, and a `strikethrough` slash
draws across at `fast`. The swap to `checkedIcon` is the same short cross-fade at
every setting: the new glyph grows in from 70% inside the button's own box.
