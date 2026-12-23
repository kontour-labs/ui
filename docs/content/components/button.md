# `Button`

<!--sample:ButtonBasics-->
```kotlin
Button(onClick = { plan() }) {
    +"Plan a trip"
}

Button(
    onClick = { delete() },
    variant = ButtonVariant.Destructive,
    size = ButtonSize.Small,
) {
    +Tabler.Outline.Trash
    +"Delete"
}
```

<!--sample:ButtonBasics-->
```svelte
<script lang="ts">
	import { Button, Icon } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
</script>

<Button onclick={plan}>Plan a trip</Button>

<Button onclick={remove} variant="destructive" size="small">
	<Icon icon={IconTrash} />
	Delete
</Button>
```

<!--compose-->
The content is a `RowContentScope`, so you write it with `+"text"` and `+icon`: see
[`dsls.md`](../dsls.md). There is no `label: String`. Because the content is a slot, a
button can hold a label with a badge, a two-line label, or a row with a trailing
chevron, without a parameter for each.
<!--/compose-->

<!--svelte-->
In Svelte the content is whatever goes between the tags: words, an `<Icon>`, a
`<Badge>`, or all three. With an `href` it is a link, a real `<a>`, which opens in a
new tab and works before the page's JavaScript has loaded. Without one it is a
`<button type="button">`, so in a form give the button that sends it `type="submit"`.
<!--/svelte-->

### Seven variants, chosen by importance rather than appearance

| Variant | For |
|---|---|
| `Primary` | The one action the screen exists for. At most one per screen. Solid, near-black |
| `Accent` | The place the product should show up as itself: "Get started", "Plan a trip". Solid, in the accent tone |
| `Secondary` | A real alternative to the primary action. Outlined |
| `Tertiary` | Supporting actions that should not compete. Filled with a soft ground |
| `Ghost` | Lowest weight: toolbar actions, inline "edit". No ground until hovered |
| `Destructive` | Deletes, cancels a booking, ends a trip |
| `DestructiveGhost` | A destructive action that should not shout, inside a menu or row |

Use `Primary` or `Accent` on a screen, not both. Two solid buttons on one screen is
one too many.

There are five sizes, `XSmall` to `XLarge`. They come from the theme's control
heights, so a row of mixed buttons, inputs and selects lines up without padding at
each call site. `Medium` is the default. `Large` and `XLarge` are for a screen's
single main call to action.

**A button is a capsule** at every one of those sizes. It reads the theme's `control`
shape, which every pressable thing in the library shares, so a `Button`, an
`IconButton` and a `Chip` in one row have the same corners. A fixed radius can't do
that: 14dp makes an `XSmall` nearly a pill and an `XLarge` nearly square. Give the
theme another `control` shape to change every action at once, or pass `shape` to
change one.

### States

**Loading** swaps the label for a spinner without changing the button's width, so a
row of buttons does not reflow when one is pressed. While it loads, the button blocks
input and announces itself as busy, so a screen-reader user knows the press was taken.

<!--sample:ButtonLoading-->
```kotlin
var saving by remember { mutableStateOf(false) }

Button(onClick = { saving = true }, loading = saving) {
    +"Save this trip"
}
```

<!--sample:ButtonLoading-->
```svelte
<script lang="ts">
	import { Button } from '@kontour-labs/ui';

	let saving = $state(false);
</script>

<Button onclick={() => (saving = true)} loading={saving}>Save this trip</Button>
```

**Disabled** styling is the same for every variant on purpose. A disabled outlined
button and a disabled solid one both mean "not available right now", and should not
look like two different controls.

### Accessibility

<!--compose-->
The content slot is the accessible name, so a button whose content is only an icon has
no name. Use `IconButton` for that: its `contentDescription` is required. Where the
label is too terse to stand alone for a screen reader, such as "Save" beside a trip,
pass a `contentDescription` like "Save this trip to Perth", and that is read in its
place. Leave it `null` and the label is the name. An avatar or a badge inside the
label stays out of the name. A component that announces nothing fails the build.

`loading = true` sets `stateDescription = loadingLabel` on the button and clears the
semantics of the spinner inside it. A screen reader says "Save this trip, saving", and
not the label followed by an unnamed progress indicator. While it runs, the button
also reports itself disabled.
<!--/compose-->

<!--svelte-->
In Svelte what is between the tags is the accessible name, so a button that is only an
icon has none. Use `IconButton` for that: its `aria-label` is required. Where the
label is too terse to stand alone for a screen reader, give an `aria-label` that says
more, such as "Save this trip to Perth". Start it with the words that are seen, so
that somebody who speaks to their computer can still ask for it.

`loading` keeps the label as the name and adds `loadingLabel` after it, sets
`aria-busy`, and ignores presses. The button stays focusable while it loads, so
the keyboard isn't sent back to the top of the page.
<!--/svelte-->

`ButtonVariant.Destructive` changes the colour and nothing that is announced.
Where the consequence matters, put it in the label: "Delete trip", not "Delete".
