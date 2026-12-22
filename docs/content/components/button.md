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
The content is a `RowContentScope`, so `+"text"` and `+icon` are the whole
vocabulary — see [`dsls.md`](../dsls.md). There is no `label: String`: a button
whose content is a slot can hold a label with a badge, a two-line label, or a
row with a trailing chevron, and none of those needed a new parameter.
<!--/compose-->

<!--svelte-->
In Svelte the content is whatever goes between the tags: words, an `<Icon>`, a
`<Badge>`, or all three. With an `href` it is a link, a real `<a>`, which opens in
a new tab and works before the page's JavaScript has loaded. Without one it is a
`<button type="button">`, so in a form give the one that sends it `type="submit"`.
<!--/svelte-->

### Seven variants, chosen by importance rather than appearance

| Variant | For |
|---|---|
| `Primary` | The one action the screen exists for. At most one per screen. Solid, near-black |
| `Accent` | The place the product should show up as itself — "Get started", "Plan a trip". Solid, in the accent tone |
| `Secondary` | A real alternative to the primary action. Outlined |
| `Tertiary` | Supporting actions that should not compete. Filled with a soft ground |
| `Ghost` | Lowest weight — toolbar actions, inline "edit". No ground until hovered |
| `Destructive` | Deletes, cancels a booking, ends a trip |
| `DestructiveGhost` | A destructive action that should not shout — inside a menu or row |

`Primary` and `Accent` are **alternatives to each other, not companions**. Two
solid buttons on one screen is still one too many.

Five sizes, `XSmall` to `XLarge`, drawn from the theme's control heights so a
row of mixed buttons, inputs and selects lines up without per-call-site padding.
`Medium` is the default; `Large`/`XLarge` are for a screen's single main call to
action.

**A button is a capsule**, at every one of those sizes. It reads the theme's
`control` shape, which every pressable thing in the library shares —
so a `Button` beside an `IconButton` beside a `Chip` is one row of one corner.
A fixed radius could not manage that: at the old 14dp an `XSmall` was nearly a
pill already and an `XLarge` was nearly square, so the component disagreed with
itself across its own size scale. Give the theme another `control` shape to change
every action at once; pass `shape` to change one.

### States

**Loading** swaps the label for a spinner *without changing the button's width*,
so a row of buttons does not reflow when one is pressed. The button also blocks
input and announces itself as busy while loading — a screen-reader user is not
left tapping a control that already took their input.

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

**Disabled** styling is shared across variants on purpose: a disabled outlined
button and a disabled solid one both mean "not available right now", and should
not look like two different controls.

### Accessibility

<!--compose-->
The content slot is the accessible name, so a button whose content is only an
icon has no name — that is what `IconButton` is for, and why its
`contentDescription` is required. Where the label is too terse to stand alone
for a screen reader — "Save" beside a trip — pass `contentDescription`, "Save
this trip to Perth", and that is read in its place; leave it `null` and the
label is the name. An avatar or a badge inside the label stays out of the
name. A component that announces nothing fails
the build, which is what replaced the guarantee the old `label: String`
parameter gave.

`loading = true` sets `stateDescription = loadingLabel` on the button and clears
the semantics of the spinner inside it, so a screen reader hears "Save this trip,
saving" rather than the label followed by an unnamed progress indicator. The
button reports itself disabled while it runs rather than merely ignoring the
press.
<!--/compose-->

<!--svelte-->
In Svelte what is between the tags is the accessible name, so a button that is
only an icon has none: that is what `IconButton` is for, and why its `aria-label`
is required. Where the label is too terse to stand alone for a screen reader,
give an `aria-label` that says more, "Save this trip to Perth", and starts with
the words that are seen, so that somebody who speaks to their computer can still
ask for it.

`loading` keeps the label as the name and adds `loadingLabel` after it, sets
`aria-busy`, and ignores presses. The button stays focusable while it loads, so
the keyboard isn't sent back to the top of the page.
<!--/svelte-->

`ButtonVariant.Destructive` changes the colour and nothing that is announced.
Where the consequence matters, put it in the label: "Delete trip", not "Delete".
