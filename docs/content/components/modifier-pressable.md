# `Modifier.pressable`

**Something of your own, pressed the way the library's buttons are.** Use it on a
tile, a card or a row you drew yourself, and it responds to a press, a hover, the
keyboard and a long press as the library's own components do.

<!--sample:PressableBasics-->
```kotlin
val stop = stops.first()
// First in the chain: what follows is what it presses, and a clip before
// it would cut off its focus ring.
Column(
    Modifier
        .pressable(
            onClick = { openStop(stop.name) },
            onLongClick = { pin(stop.name) },
            onLongClickLabel = "Pin",
        )
        .clip(Theme.shapes.container)
        .background(Theme.colours.surfaceSunken)
        .padding(Theme.spacing.md),
) {
    Text(stop.name, style = Theme.typography.titleSmall)
    Text("${stop.routes} routes", style = Theme.typography.bodySmall, colour = Theme.colours.contentMuted)
}
```

<!--sample:PressableBasics-->
```svelte
<script lang="ts">
	import { pressable, Text } from '@kontour-labs/ui';
</script>

<button
	class="tile"
	onclick={() => openStop(stop.name)}
	{@attach pressable({ onlongpress: () => pin(stop.name), longPressLabel: 'Pin' })}
>
	<Text textStyle="titleSmall">{stop.name}</Text>
	<Text textStyle="bodySmall" colour="contentMuted">{stop.routes} routes</Text>
</button>

<style>
	.tile {
		display: grid;
		gap: var(--k-spacing-xs);
		padding: var(--k-spacing-md);
		border: 0;
		border-radius: var(--k-shape-container);
		background-color: var(--k-colour-surface-sunken);
		color: inherit;
		text-align: start;
	}
</style>
```

<!--svelte-->
In Svelte it is an attachment, `pressable()`, for a `<button>` or an `<a>`. The
element brings the click, the keyboard, `disabled` and what a screen reader says,
and the attachment brings the rest.
<!--/svelte-->

A click handler gives you the press and nothing else. This gives you:

| | What | The same as |
|---|---|---|
| **The press** | The tonal wash in its shape, the slight shrink, and the minimum time that makes a quick tap seen at all | Every button |
| **Hover** | A wash under a mouse, and nothing left behind by a finger | Every button |
| **The keyboard** | The focus ring, round its shape, and thicker at high contrast | Every control: see [Focus](../accessibility.md#focus) |
| **The pointer** | A hand over it on a desktop or the web | Every button |
| **The target** | [Full size](../accessibility.md#touch-targets) to a finger however small it is drawn | Every button |
| **The long press** | If you want one, felt as the library's long press | The haptics table in [Theming](../theming.md) |
| **What is said** | A button, and the long press named | — |

<!--compose-->
Three of those are modifiers by themselves: `Modifier.focusRing`,
[`Modifier.pointerCursor`](modifier-pointer-cursor.md) and
`Modifier.minimumTouchTarget`.
<!--/compose-->

<!--compose-->
**Put it first**, before the `clip` and the ground. What comes after it is what it
presses: the shrink takes the ground with the content, and the wash is drawn over both
in `shape`. A `clip` before it cuts off the focus ring, which is drawn just outside.
The modifier can't avoid that itself, because a clip earlier in the chain bounds
everything drawn after it.

**Pass the shape it is clipped to.** The wash and the ring follow `shape`. By default
that is the library's container corners, so on a tile with other corners the wash
won't match.
<!--/compose-->

<!--svelte-->
In Svelte the wash and the ring follow the element's own `border-radius`, so there
is no shape to pass. Leave `overflow: hidden` off it: the finger's extra room is
outside its edges, and that would cut it off.
<!--/svelte-->

**A plain press makes no haptic**, as the library's buttons make none. A long press
makes the library's own, once.

<!--compose-->
The platform's long-press haptic is turned off for it, since both would be a double
buzz.
<!--/compose-->

**Large things should not shrink.** A `pressScale` of 1 keeps the wash and drops the
shrink. That is right for a card or a whole row, where the surface moving looks like a
flinch.

**Some things should show no press at all.** Turning `showsPress` off drops the wash,
the shrink and the hover wash, and keeps everything else: the focus ring, the pointer,
the role and the labels, the target and the long press. Use it for something drawn,
where what it opens is the answer to the press: a picture that opens, a card that
closes, one carriage on a diagram of a train. Turn `minimumTouchTarget` off too where
it is small and close to its neighbours.

```kotlin
TrainUnit(
    unit,
    Modifier.pressable(
        onClick = { show(unit) },
        shape = Theme.shapes.small,
        onClickLabel = unit.name,
        showsPress = false,
        minimumTouchTarget = false,
    ),
)
```

<!--sample:PressableQuiet-->
```svelte
<script lang="ts">
	import { pressable } from '@kontour-labs/ui';
</script>

<button
	class="unit"
	aria-label={unit.name}
	onclick={() => show(unit)}
	{@attach pressable({ showsPress: false, minimumTouchTarget: false })}
>
	<TrainUnit {unit} />
</button>

<style>
	.unit {
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-small);
		background: none;
		color: inherit;
	}
</style>
```

<!--compose-->
`showsPress` was added for 0.5.13. `onDoubleClick` is there too. A double tap delays
every single tap by the time it waits for the second, so give one only where the
double tap is worth that.

**For an option, give `selected`.** It makes the element one of a set, such as a tab,
a chip or a choice you draw yourself. It is reported as selected or not, and keeps its
long press. Give `role` as the kind of option: `Role.Tab`, `Role.RadioButton`. Leave
`selected` null for an action.

**The target can be reach without room.** `minimumTouchTarget = false` stops it
reserving the 48dp. Use it for small things that sit close on purpose, such as chips
in a wrapping row or rows inside a card, where the reserved room would push them
apart. A touch near one still reaches it, by the platform's own reach for a small
target, which gives a touch between two to the nearer.
<!--/compose-->

<!--svelte-->
**In Svelte an option says so in ARIA.** Give the element `aria-pressed`, or a
`role` of `radio` or `tab` with its `aria-checked` or `aria-selected`.

**The target is reach and not room.** Nothing moves apart to make way for it: a finger
can press a little way outside something small. Turn `minimumTouchTarget` off for
small things that sit close on purpose, whose reach would cover each other.
<!--/svelte-->

---

## Accessibility

<!--compose-->
It is a button to a screen reader unless you pass another `role`, or `null` where the
content already says what it is. With `selected`, it is announced as selected or not,
as the library's own tabs and chips are. `onClickLabel` names what a press does where
the content does not. `onLongClickLabel` names the long press, which is otherwise
announced as a bare "long press" action. A long press can always be reached from the
accessibility actions, so it is never the only way to something.
<!--/compose-->

<!--svelte-->
In Svelte it is whatever the element is, a button or a link, called by what is in
it. `longPressLabel` is read as its description. The long press is on the keyboard
as well, on the key that opens a menu and on Shift+F10, which a screen reader is
told. A reader may still never find it, so don't make it the only way to
something.
<!--/svelte-->

Disabled, it is announced as disabled, takes no presses, and shows the arrow and not
the hand. Draw the disabled look yourself, because the modifier does not know what
your content is.

At high contrast the focus ring thickens with every other line, and the press wash is
the scheme's own overlay, which the high-contrast schemes already strengthen. The
ground and the edge are yours: at high contrast, give a quiet ground the edge the
library's own tiles get.

<!--compose-->
That is `contrastEdge()?.let { Modifier.border(it, shape) } ?: Modifier`, which is
null at the standard tier and leaves it untouched.
<!--/compose-->

<!--svelte-->
In Svelte `--k-high-contrast` is 1 at that tier and 0 otherwise, so the edge is
`border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid
var(--k-colour-outline)`.
<!--/svelte-->

Under [reduced motion](../tokens.md#motion) the shrink is dropped and the wash
remains, so the tile still answers the press.
