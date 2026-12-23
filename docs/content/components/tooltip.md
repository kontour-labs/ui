# `Tooltip`

*Also on this page: `Modifier.tooltip`.*

The name of a control the user is pointing at.

<!--sample:TooltipBasics-->
```kotlin
// The modifier is what a caller nearly always wants: it tracks hover and
// focus itself and honours the input modality, so it never appears from a
// touch that was really a tap.
IconButton(
    icon = Tabler.Outline.Bookmark,
    contentDescription = "Save this trip",
    onClick = { save() },
    modifier = Modifier.tooltip("Save this trip"),
)

// The component, for a tooltip whose visibility you own — a coach mark on
// first run, or one shown from a keyboard shortcut.
var open by remember { mutableStateOf(false) }
Box {
    Button(onClick = { open = !open }, variant = ButtonVariant.Secondary) { +"Recentre" }
    // A press anywhere else asks it to go.
Tooltip(visible = open, onDismissRequest = { open = false }) { +"Bring the map back to you" }
}
```

<!--sample:TooltipBasics-->
```svelte
<script lang="ts">
	import { Button, IconButton, Tooltip, tooltip } from '@kontour-labs/ui';
	import { IconBookmark } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- The attachment is what a caller nearly always wants: it tracks hover and
     focus itself, and never appears from a touch that was really a tap. -->
<IconButton icon={IconBookmark} aria-label="Save this trip" onclick={save} {@attach tooltip('Save this trip')} />

<!-- The component, for a tooltip whose visibility you own: one shown on a
     first run, or from a keyboard shortcut. A press anywhere else closes it. -->
<span>
	<Button variant="secondary" onclick={() => (open = !open)}>Recentre</Button>
	<Tooltip bind:visible={open}>Bring the map back to you</Tooltip>
</span>
```

Most callers want the tooltip that attaches to a control, not the component:
[`Modifier.tooltip`](#modifiertooltip) in Compose and `{@attach tooltip(…)}` in Svelte.
It tracks hover and focus, and honours the tracked [input
modality](../overlays.md#input-modality), so a tooltip never appears from a touch that
was really a tap.

**A press anywhere else closes it**, whatever opened it: a long press, a hover or focus.
A press anywhere but on its control or on the tooltip counts. The press still does what
it was aimed at, so a tap on the button beside the tooltip presses that button too. A
tap on the tooltip leaves it open, as a plain tooltip does on every platform. On touch,
a tap on the control itself closes the tooltip as well, and presses the control. The
long press that opened it does not.

The component asks to be closed, as a dialog does: a press elsewhere calls its
`onDismissRequest`.

<!--compose-->
A tooltip whose caller passes none stays until the caller hides it.
<!--/compose-->

<!--svelte-->
In Svelte a tooltip with a bound `visible` and no `onDismissRequest` closes itself. One
a finger opened also goes by itself after four seconds, and Escape closes any.
<!--/svelte-->

## `Modifier.tooltip`

<!--compose-->
```
Modifier.tooltip("Save this trip")
```
<!--/compose-->

<!--svelte-->
In Svelte it is an attachment, `{@attach tooltip('Save this trip')}`, on the control
itself.
<!--/svelte-->

It also takes the bubble's slots, as the component does: words and an icon beside them,
set at the bubble's own size and ink.

```kotlin
Modifier.tooltip {
    +Tabler.Outline.CurrentLocation
    +"Bring the map back to you"
}
```

<!--sample:TooltipWithIcon-->
```svelte
<script lang="ts">
	import { Button, Icon, tooltip } from '@kontour-labs/ui';
	import { IconCurrentLocation } from '@tabler/icons-svelte-runes';
</script>

{#snippet hint()}
	<Icon icon={IconCurrentLocation} />Bring the map back to you
{/snippet}

<Button {@attach tooltip(hint)}>Recentre</Button>
```

A tooltip is not an accessible name. A screen reader reads the control's own, so an icon
button still needs one. The tooltip is for people who can see the icon and cannot name
it.

## A card to read off

The `Card` style draws the bubble as a small card instead. It has the raised surface,
edge and shadow of a menu, and stands a little off what it is about, with no arrow. Use
it for a few lines with figures in them, which the inverse bubble's small, tight type
does not suit. A chart's tooltip is one.

```kotlin
Box {
    Meter(value = charge)
    Tooltip(visible = showingCharge, side = OverlaySide.End, style = TooltipStyle.Card) {
        +"81% charged, full by 6:40"
    }
}
```

<!--sample:TooltipCard-->
```svelte
<script lang="ts">
	import { Button, Meter, Tooltip } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = !open)}>Charge</Button>
<div>
	<Meter value={0.81} aria-label="Charge" />
	<Tooltip bind:visible={open} side="end" tooltipStyle="card">81% charged, full by 6:40</Tooltip>
</div>
```

**A tooltip opens where the whole of it fits.** `side` is where it goes when it fits
there. When it does not, it opens on the other side, and then beside the control, trying
the roomier side first. It scrolls only when no side of the control has room for all of
it, which can still happen at a phone's size with large type. A card needs more room on
a side before it opens there: the width of a card, so its rows do not break their names
over two lines.

---

## Accessibility

**A tooltip is not an accessible name.** Give an icon button a name of its own, which is
what a screen reader reads.

<!--svelte-->
In Svelte the control is described by its tooltip while it shows (`aria-describedby`),
so a tooltip that says more than the name is read after it.
<!--/svelte-->

The attached tooltip appears on keyboard focus as well as on hover. It honours the
tracked input modality, so it never appears from a touch that was really a tap.

<!--compose-->
The coach-mark form merges its title and body into one description (`"$title. $text"`),
so it is announced as a sentence and not as two unrelated nodes. Its dismiss button
carries a real label.
<!--/compose-->

At high contrast the bubble is the enhanced scheme's inverse surface and ink, which
already stand apart from the page, so it takes no edge. A card keeps its edge and shadow
at every tier, as a menu does.

<!--compose-->
A coach mark's dismiss button is a ghost button and gains the edge those take at this
tier. Under reduced motion a coach mark fades in as a tooltip does.
<!--/compose-->

Under reduced motion a tooltip fades in where it will sit instead of scaling up into
place, and arrives without overshoot.
