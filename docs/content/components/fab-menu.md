# `FabMenu`

<!--sample:FabMenuBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

FabMenu(
    expanded = open,
    onExpandedChange = { open = it },
    icon = Tabler.Outline.Plus,
    contentDescription = "Add",
) {
    item(Tabler.Outline.Star, "Save stop") { save(); open = false }
    item(Tabler.Outline.CurrentLocation, "Nearby") { nearby(); open = false }
    item(Tabler.Outline.Navigation, "Directions") { start(); open = false }
}
```

<!--sample:FabMenuBasics-->
```svelte
<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconNavigation, IconPlus, IconStar } from '@tabler/icons-svelte-runes';
</script>

<FabMenu icon={IconPlus} aria-label="Add">
	<FabMenuItem icon={IconStar} label="Save stop" onclick={save} />
	<FabMenuItem icon={IconCurrentLocation} label="Nearby" onclick={nearby} />
	<FabMenuItem icon={IconNavigation} label="Directions" onclick={start} />
</FabMenu>
```

The anchor **is** a `FloatingActionButton` — same `FabSize`, same shape, same
press scale — so a screen that already has a FAB gains a menu by changing the
call rather than by swapping the component for a lookalike. The plus rotates 45°
into a cross as it opens; pass `expandedIcon` when the resting icon is something
a rotation does not usefully transform.

<!--svelte-->
In Svelte an item closes the menu by itself when it is pressed. Bind `expanded`
where something else opens or closes it.
<!--/svelte-->

**Three layouts, and none of them takes a direction.**

| | |
|---|---|
| `Vertical` | The default. Labelled beside each item, because a column has room. |
| `Horizontal` | A row beside the button. Labelled **above each item and turned 45°**. |
| `Fan` | An arc. Icons only — its items already sit at angles with no clear direction to turn a label into. |

All three pick which way to open from where the button finds itself in the
window: bottom-right opens up and to the left, top-left opens down and to the
right, and nothing has to be told which corner it is in. Where the room runs out
the spacing **compresses** rather than clamping — clamping each item to the
window independently puts every item past the wall on the same point, and three
actions become one pile with two of them unreachable.

**A row used to be unlabelled**, and that was the arrangement where a reader most
needed telling what three unmarked icons do. Laid flat there is genuinely nowhere
to put the words — two items are 8dp apart and a label is forty wide — so they go
above their buttons and lean.

The angle is arithmetic rather than taste. Two labels turned by θ and sitting `d`
apart have `d × sin θ` of clearance between them measured perpendicular to the
text, so at 45° items 48dp apart leave 34dp for a chip about 28dp tall, and at 30°
the same items leave 24dp and the chips touch. Steeper than 45° starts to read as
vertical text and buys height nothing needs.

They lean the way the text runs: up and to the right from the foot of each
label in a left-to-right language, and up and to the left in a right-to-left
one, so the words read away from their button rather than down into it.

Note that the compression above interacts with this: a menu with less room than
it wants gets a tighter step, and a tight enough step will overlap its labels
before it overlaps its buttons. A speed dial in a corner has the room; one in the
middle of a narrow window does not, and that is the case to check when the labels
look crowded.

**A label is part of its button.** A tap on the words does what a tap on the
button does, and closes the menu: they are the larger target, and the one the eye
lands on. Pressing either shows the press on both. A disabled item's label does
nothing, as its button does. The label is not a second stop for the keyboard, or a
second node for a screen reader: the button beside it is both.

Assistive tech was never affected by any of this. Every item has always been
*named* — the labels were emitted and simply not drawn — so this is a visual
change rather than an accessibility one, however it was reported.

**The items render into the [`OverlayHost`](../overlays.md)**, anchored to the
FAB, for the reason a menu does: a FAB sits in a corner, and items expanding out
of a corner leave whatever box put it there. The FAB itself stays put, behind a
transparent scrim — so tapping it again closes the menu without a second handler,
the same bargain `DropdownMenu` strikes with its trigger. Give it a `scrim` of
`ScrimStyle.Dimmed` where the actions deserve the whole screen.

<!--sample:FabMenuFan-->
```kotlin
var open by remember { mutableStateOf(false) }

FabMenu(
    expanded = open,
    onExpandedChange = { open = it },
    icon = Tabler.Outline.Stack,
    contentDescription = "Map layers",
    layout = FabMenuLayout.Fan,
    expandedIcon = Tabler.Outline.X,
    scrim = ScrimStyle.Dimmed,
) {
    item(Tabler.Outline.Bus, "Buses") { openLayers() }
    item(Tabler.Outline.Train, "Trains") { openLayers() }
    item(Tabler.Outline.Bike, "Bike paths") { openLayers() }
}
```

<!--sample:FabMenuFan-->
```svelte
<script lang="ts">
	import { FabMenu, FabMenuItem } from '@kontour-labs/ui';
	import { IconBike, IconBus, IconStack, IconTrain, IconX } from '@tabler/icons-svelte-runes';
</script>

<FabMenu icon={IconStack} aria-label="Map layers" layout="fan" expandedIcon={IconX} scrim="dimmed">
	<FabMenuItem icon={IconBus} label="Buses" onclick={openLayers} />
	<FabMenuItem icon={IconTrain} label="Trains" onclick={openLayers} />
	<FabMenuItem icon={IconBike} label="Bike paths" onclick={openLayers} />
</FabMenu>
```

The items leave **one after another**, nearest first, and gather back into the
button furthest-first — which is what makes it read as one thing unfolding
rather than five things appearing. Under reduced motion the stagger is dropped
entirely: a sequence is still movement, and it drags the eye across the screen
exactly as that preference asks it not to.

Each item is a real button with its own touch target, so the
[minimum](../accessibility.md#touch-targets) applies to every one of them rather
than to the menu as a whole.

> Items default to `surfaceRaised` with a **hairline border**, and the border is
> not decoration. In the light scheme `background`, `surface` and `surfaceRaised`
> are all the same white, so a light FAB without it is a white circle on a white
> page held together by its shadow alone — legible over a map, and not much else.
> It is the same hairline `OverlaySurface` puts round every menu and popover.
> Pass `null` as `itemBorder` on a menu that only ever floats over photography.

---

## Accessibility

The trigger's name **changes when the menu opens**, so a screen reader is told the
control now closes rather than opens. That is the pattern for any button whose
meaning flips.

<!--compose-->
The open name is `expandedContentDescription`.
<!--/compose-->

<!--svelte-->
In Svelte the open name is `expandedLabel`, "Close" unless you say otherwise. The
open menu is a dialog called by the trigger's own `aria-label`, and the focus goes
to its first item.
<!--/svelte-->

Each item announces its own `label`; the icon inside it is cleared, so the label
is heard once.

The menu is a set of buttons that appear on demand, so the same rule as a context
menu applies: an action that lives only here is unreachable for anyone who does
not find the trigger.

At high contrast the hairline round each item and label is drawn thicker and in
the near-ink `outline`, since `outlineSubtle` equals `outline` at this tier. The
trigger is a solid button and gains an edge only while disabled, as every
floating action button does.

Each item landing is felt as a soft tick, the wave of them running out from the
button as the items do, a little softer each time. Each tick comes from its own
item, on the frame it arrives, and the items leave 50ms apart so that each is
felt on its own. They were 28ms apart and played as one pattern worked out in
advance, which arrived as a rumble once the last item had landed. Nothing plays
on the way back, and the Haptics setting reaches it as it reaches every haptic.

Under reduced motion the items appear where they rest and fade in together: no
flight out of the button, no growth from half size and no stagger — and one tick
as they arrive. Without an
`expandedIcon`, the trigger's icon becomes a close glyph when the menu opens
instead of turning, and no button here shrinks on a press.
