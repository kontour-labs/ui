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

The anchor is a `FloatingActionButton`, with the same `FabSize`, shape and press
scale, so a screen that already has a FAB gains a menu by changing the call. The plus
rotates 45° into a cross as it opens. Pass `expandedIcon` when a rotation doesn't make
sense for the resting icon.

<!--svelte-->
In Svelte an item closes the menu by itself when it is pressed. Bind `expanded`
where something else opens or closes it.
<!--/svelte-->

**There are three layouts, and none of them takes a direction.**

| | |
|---|---|
| `Vertical` | The default. Labelled beside each item, because a column has room. |
| `Horizontal` | A row beside the button. Labelled above each item, turned 45°. |
| `Fan` | An arc. Icons only, because its items already sit at angles, with no clear direction to turn a label into. |

All three pick which way to open from where the button is in the window: bottom-right
opens up and to the left, top-left opens down and to the right. You don't say which
corner it is in. Where the room runs out, the spacing compresses. Clamping each item
to the window instead would put every item past the edge on the same point, and some
of them could not be reached.

**A row's labels go above its buttons and lean.** Laid flat there is no room for the
words: two items are 8dp apart, and a label is forty wide.

The 45° is worked out from the room there is. Two labels turned by θ and sitting `d`
apart have `d × sin θ` of clearance between them, measured perpendicular to the text.
At 45°, items 48dp apart leave 34dp for a chip about 28dp tall. At 30° the same items
leave 24dp and the chips touch. Steeper than 45° starts to look like vertical text,
and the extra height isn't needed.

They lean the way the text runs, so the words read away from their button: up and to
the right from the foot of each label in a left-to-right language, and up and to the
left in a right-to-left one.

A menu with less room than it wants compresses its spacing, and that can make its
labels overlap before its buttons do. A menu in a corner has the room. One in the
middle of a narrow window does not, so check that case when the labels look crowded.

**A label is part of its button.** A tap on the words does what a tap on the button
does, and closes the menu: the words are the larger target, and the one people look
at. Pressing either shows the press on both. A disabled item's label does nothing, as
its button does. The label is not a second stop for the keyboard, or a second node for
a screen reader: the button beside it is both.

Every item is named for a screen reader in every layout, whether or not its label is
drawn.

**The items render into the [`OverlayHost`](../overlays.md)**, anchored to the FAB, as
a menu's do. A FAB sits in a corner, and items expanding out of a corner leave
whatever box put it there. The FAB itself stays put, behind a transparent scrim, so
tapping it again closes the menu without a second handler. `DropdownMenu` treats its
trigger the same way. Give the menu a `scrim` of `ScrimStyle.Dimmed` where the actions
deserve the whole screen.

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

The items leave one after another, nearest first, and gather back into the button
furthest first, so they look like one thing unfolding. Under reduced motion there is
no stagger, because a sequence is still movement across the screen.

Each item is a real button with its own touch target, so the
[minimum](../accessibility.md#touch-targets) applies to every one of them and not to
the menu as a whole.

> Items default to `surfaceRaised` with a **hairline border**, the same one
> `OverlaySurface` puts round every menu and popover. In the light scheme
> `background`, `surface` and `surfaceRaised` are all the same white, so without the
> border a light item is a white circle on a white page, with only its shadow to mark
> it. Pass `null` as `itemBorder` on a menu that only ever floats over photography.

---

## Accessibility

The trigger's name **changes when the menu opens**, so a screen reader is told that
the control now closes the menu. Do the same for any button whose meaning flips.

<!--compose-->
The open name is `expandedContentDescription`.
<!--/compose-->

<!--svelte-->
In Svelte the open name is `expandedLabel`, "Close" unless you say otherwise. The
open menu is a dialog called by the trigger's own `aria-label`, and the focus goes
to its first item.
<!--/svelte-->

Each item announces its own `label`. The icon inside it is cleared, so the label is
heard once.

The menu is a set of buttons that appear on demand, so the rule for a context menu
applies: an action that lives only here can't be reached by anyone who does not find
the trigger.

At high contrast the hairline round each item and label is drawn thicker and in the
near-ink `outline`, since `outlineSubtle` equals `outline` at this tier. The trigger
is a solid button and gains an edge only while disabled, as every floating action
button does.

Each item is felt as a soft tick as it lands, a little softer each time. Each tick
comes from its own item, on the frame it arrives, and the items leave 50ms apart so
that each is felt on its own. At 28ms apart they ran together as a rumble. Nothing
plays on the way back, and the Haptics setting applies to these ticks as to every
haptic.

Under reduced motion the items appear where they rest and fade in together, with one
tick as they arrive. They do not fly out of the button, grow from half size or
stagger. Without an `expandedIcon`, the trigger's icon becomes a close glyph when the
menu opens instead of turning, and no button here shrinks on a press.
