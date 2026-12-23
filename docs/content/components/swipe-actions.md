# `SwipeActions` / `SwipeToDismiss`

Actions revealed by a sideways drag. `SwipeActions` reveals buttons;
`SwipeToDismiss` removes the row.

At rest it looks like any other row, so nothing shows that the gesture exists. To
hint at it on first run, move a row that is already drawn with the state's
`animateTo`, or start one already open.

<!--compose-->
That is `state.animateTo(SwipeValue.End)`, and
`rememberSwipeActionsState(initialValue = SwipeValue.End)`.
<!--/compose-->

<!--svelte-->
In Svelte that is `swipe.animateTo('end')` on a `SwipeActionsState` given to the row as
its `state`, and `new SwipeActionsState({ initialValue: 'end' })`, which is open in the
server's HTML too.
<!--/svelte-->

**Up to three squircles grow out of the side, one after another.** Each action is
its own button in the row's shape and its own colour, with page showing between
them. The one at the screen edge grows first. The next starts only when the row
has moved far enough to make room for it. A button is never taller than it is
wide, so it is small and round when it appears, and full height by the time the
row has uncovered it.

**The icon and label grow in with their button.** The icon fades and scales up as
the button arrives. Once the button is tall enough for both, the label fades in
under it while the space for it opens. Under reduced motion both only fade.

**Order runs from the screen edge in toward the row**, on both sides. The first
action of a list is the one furthest from the row, and the last is the one against
the row's edge. This is because a full swipe runs the first action of the side,
which takes the whole strip starting from the screen edge.

All of this mirrors in a right-to-left layout.

<!--compose-->
The offset is a logical one: positive is toward the trailing edge in both directions.
The component turns the finger's physical movement into it once, and
`Modifier.offset {}` mirrors it back, so don't flip it again yourself.
<!--/compose-->

An action shows its label only where there is room for one. A single-line row is
48dp and an icon above a label needs 59, so on short rows the icon stands alone.
A screen reader is still given the label.

## How it decides

**In a row that can be reordered, it waits out the hold.** Inside a
`ReorderableItem` on a touchscreen, holding the row lifts it. There, a swipe is
claimed only once the finger has gone 24dp sideways, which is the wander a hold
allows, so a fingertip that rolls as it presses does not swipe the row and stop it
lifting. The row catches up with the finger as it claims. Once the row has lifted,
the swipe cannot take the gesture.

**Direction decides whose gesture it is, and early.** A drag within 45° of
sideways is the row's from a few pixels in, and anything steeper is the list's.
A thumb moves in an arc, so a sideways swipe always has some drop in it. The
pixels spent deciding are not lost: the row moves by all of them once it has the
gesture.

**Past the point of no return, letting go commits, at any speed.** The point is
48dp past the actions and at least 55% of the row. It is never within 24dp of the
row's far edge, so it can always be reached. On the way there the outermost
action, the one a full swipe runs, takes all the width the finger adds and pushes
the others smaller. At the line it has the whole strip and they are gone, and one
`DragThreshold` buzz marks it. Backing off by 16dp undoes it, with a second buzz.
A side where no action takes a full swipe shares the extra width evenly.

**Short of it, a flick opens or closes the actions** by the way it was thrown. A
flick is 400dp/s and at least 12dp of travel, and never commits on its own. A slow
release goes by where the row is:

- Several actions open once the first is out in full, where its soft tick plays.
- A single action opens a third of the way in (`swipePositionalThreshold`, 0.35).
- An open row closes a third of the way out.

**The whole row drags, its buttons included.** A drag that starts on a revealed
action moves the row, as one on the row does. A tap on a button is still the
button's, because the drag takes the gesture only once it has moved.

**Past the last place it can rest, the row gives.** This is towards a side with no
actions, or beyond a side's actions where there is no full swipe. The row follows
the finger a little way, less for every pixel, and comes back when let go. Under
reduced motion it does not give.

**A tap on a row that is showing its actions closes it**, and does not also reach
the row's own click. A tap on one of the buttons runs that action and closes the
row.

**A press anywhere else closes it too**, as in a SwiftUI list: another row, a
button, the list scrolled. That press still does what it does, such as the other
row's click or the button's action, while the open row slides shut.

<!--compose-->
Presses are seen at the app's [`OverlayHost`](../overlays.md). Without one round the
app, a press on another swipe row still closes it, and one on anything else does not.
<!--/compose-->

<!--svelte-->
In Svelte presses are seen anywhere on the page, with an `OverlayHost` or without. The
focus going elsewhere closes the row too, and so does Escape.
<!--/svelte-->

**So does a scroll anywhere else, from a wheel or a trackpad**: a carousel or a
table scrolled across, a row of chips, another swipe row, the list scrolled down.
The scroll still scrolls what it was aimed at, and it is seen where presses are. A
scroll on the open row itself moves that row, as below, and does not close it.

**There is a buzz at the threshold, and a soft tick as each action reaches its
full size.** The tick plays once per action and only while it grows, so a finger
resting where one fills gives one tick. A row opened or closed in code, with
`animateTo`, gives no haptics.

**Three actions a side, and the fourth is refused.** One target is 88dp, so three
is 264dp of travel and already most of a phone's width. Nobody could reach a
fourth, and refusing it is better than silently hiding it.

**A full swipe ends on a tick.** Let go past the point of no return and the row
goes to the far edge, where the outermost action holds the whole strip and the
others stay folded away. Its icon gives way to a check mark, drawn in a stroke.
The row holds a moment to show it, then the action runs and the row comes home.
The tick starts when you let go: the icon leaves while the row is still
travelling, and the stroke begins about as it arrives, a tenth of a second after
release. Only the action waits for the row to settle.

**Once the tick shows, the swipe is taken.** Nothing pulls the row back from there, so
it never shows a tick for something it then doesn't do. A trackpad or a wheel may not
say when it was let go of. The tick then waits for at most a third of a second, and
scrolling the other way before that takes the swipe back. After a flick it waits less.

Turn `fullSwipeConfirmation` off to run the action the moment the row arrives,
for a list where the row disappearing is confirmation enough. Under reduced motion
the tick appears whole and does not draw itself.

**A tapped action ticks too.** The tapped button turns its icon into the same
check mark and holds it for the same moment. Then the action runs and the row
closes. The row stays put meanwhile. With `tapConfirmation` off, a tapped action runs at
once. An action run by a screen reader while the row covers it runs at once either way.

**Each action can decide for itself.** `fullSwipeConfirmation` and
`tapConfirmation` on a `SwipeAction` win over the row's, either way. A removal
that a toast with an undo already confirms can do without the tick, while the pin
beside it keeps one. An action that opens a menu or a sheet needs no tick either.
Left out, an action does what the row does.

<!--sample:SwipeActionOwnTick-->
```kotlin
SwipeActions(
    end = listOf(
        // Undone from the toast it raises, so it runs as the row arrives.
        SwipeAction(
            label = "Remove",
            icon = Tabler.Outline.Trash,
            onAction = { remove(stop.name) },
            background = Theme.colours.danger.solid,
            fullSwipeConfirmation = false,
            tapConfirmation = false,
        ),
        SwipeAction(
            label = "Pin",
            icon = Tabler.Outline.Pin,
            onAction = { pin(stop.name) },
            background = Theme.colours.accent.solid,
        ),
    ),
) {
    ListItem {
        +stop.name
        supporting { +"${stop.routes} routes" }
    }
}
```

<!--sample:SwipeActionOwnTick-->
```svelte
<script lang="ts">
	import { ListItem, SwipeActions } from '@kontour-labs/ui';
	import { IconPin, IconTrash } from '@tabler/icons-svelte-runes';
</script>

<SwipeActions
	end={[
		// Undone from the toast it raises, so it runs as the row arrives.
		{
			label: 'Remove',
			icon: IconTrash,
			onAction: () => remove(stop.name),
			background: 'danger.solid',
			fullSwipeConfirmation: false,
			tapConfirmation: false,
		},
		{ label: 'Pin', icon: IconPin, onAction: () => pin(stop.name), background: 'accent.solid' },
	]}
>
	<ListItem label={stop.name} supporting="{stop.routes} routes" />
</SwipeActions>
```

**A full swipe runs the outermost action**, which is the first one declared and
the one at the screen edge. `fullSwipe` says whether the side has a full swipe at
all. It does not choose which action. A side where no action opted in has no point
of no return: however far it is carried, it opens.

On a desktop a sideways scroll moves the row as a drag would.

<!--svelte-->
In Svelte a trackpad's two-finger push moves the row 0.6 of a pixel for each one, and a
wheel turned with Shift held moves it 24px a notch. The gain is below one because a
trackpad's pixels are accelerated, and a flick would otherwise carry the row across its
actions. A browser does not say when the fingers lift, so the row settles by where it is
once the scroll has been quiet for a moment.

A scroll is the row's only if it begins clearly sideways, twice as far across as up or
down. A vertical scroll with a little drift in it stays the list's. While the row has
it, the browser does not take it for its own way back a page.

**A scroll can make a full swipe**, the way a drag does. Carried past the point of no
return, it runs once the trackpad is only coasting, or once it has been quiet for a
moment. Backing off before then undoes it, as it does under a finger.
<!--/svelte-->

<!--compose-->
- **A trackpad's two-finger push** follows the fingers at
  `SwipeActionsDefaults.TrackpadGain`, 0.6 of a pixel for each one, and settles
  when they lift. The gain is below one because a trackpad's pixels are
  accelerated, and a flick would otherwise carry the row across its actions. On a
  Mac the push arrives as a pan, in pixels.
- **A mouse's sideways wheel** moves the row 24dp a notch and settles shortly after
  the last. Two clicks open a single action, four the first of several.
- **In a browser** a scroll arrives in pixels, not notches. A trackpad follows the
  fingers the same way, and a click of a wheel moves the row a notch.

A scroll is the row's only if it begins clearly sideways: over a whole touch slop,
and twice as far across as up or down. A vertical scroll with a little drift in it
stays the list's. A pan is thrown open only at three times the speed a finger's
flick needs, which an ordinary push does not reach. Otherwise it settles by where
it is.

**A scroll can make a full swipe**, the way a drag does. Carried past the point of
no return, the outermost action takes the strip with the same buzz. It runs when
the gesture ends there: a trackpad's pan when the fingers lift, a wheel's scroll
once it has been quiet. Backing off before then undoes it, as it does under a
finger.
<!--/compose-->

**`SwipeToDismiss` needs an undo.** Without one, a swipe made by mistake loses
data. Pair it with a [`Toast`](../overlays.md) that carries the undo.

<!--sample:SwipeToDismissBasics-->
```kotlin
SwipeToDismiss(
    onDismissRequest = { remove(stop.name) },
    label = "Remove",
    icon = Tabler.Outline.Trash,
) {
    ListItem {
        +stop.name
        supporting { +"${stop.routes} routes" }
    }
}
```

<!--sample:SwipeToDismissBasics-->
```svelte
<script lang="ts">
	import { ListItem, SwipeToDismiss } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
</script>

<SwipeToDismiss label="Remove" icon={IconTrash} onDismissRequest={() => remove(stop.name)}>
	<ListItem label={stop.name} supporting="{stop.routes} routes" />
</SwipeToDismiss>
```

### In a group of rows

A row joined to its neighbours takes their shape, so it clips square where it
meets the next row.

<!--compose-->
Pass it the same shape as the `ListItem` inside it: `shape =
position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner,
Orientation.Vertical)`.
<!--/compose-->

<!--svelte-->
In Svelte it does that by itself in a [`ListGroup`](list-item.md) or a
[`ListSection`](list-section.md), so there is nothing to pass. `shape` is for a row that
is not a `ListItem`.
<!--/svelte-->

**Its actions do not take that shape.** Each has the shape of a row on its own, which
is what `actionShape` is unless you say. An action has no neighbour on
the side that faces another row, so a square corner there would look broken. Pass
`actionShape` only when your rows are not the default shape.

### On a tall row

**An action is never taller than a two-line row, 64dp**, however tall its row is.
On a row with a picture or a paragraph in it, the action sits centred, and a full
swipe's takeover grows across the strip and not down it. `maxActionHeight` moves
the cap. The cap never goes below what the icon and label need, so at large type
it grows with them. An infinite one makes the buttons as tall as the row.

---

## Accessibility

<!--compose-->
Every action is exposed as a `CustomAccessibilityAction` on the row, so a swipe is
never the only way to reach one.
<!--/compose-->

<!--svelte-->
In Svelte every action is a real button, so a swipe is never the only way to reach one.
They come after the row, for a screen reader and for the Tab key, and each is described
by the row it belongs to. Tabbing to one slides the row aside to uncover it, and Enter
or Space runs it. After that the focus goes back to the row. Escape closes the row and
puts the focus back on it.

Each is a stop for the Tab key, so a long list of rows with three actions each is a long
way through. Offer fewer there, or put them in a menu.
<!--/svelte-->

A disabled row offers none of them, as it offers no swipe.

`label` is both what that action announces and the visible label. It is one string
so the two cannot disagree: a button cannot say *Delete* and announce *Archive*.

The buttons' icons are decorative, and each button is named by its action's `label`.
The row's own content is unchanged by the swipe.

At high contrast the action buttons keep the grounds you gave them, with their
icon and label in whichever ink reads on each. The tick a full swipe draws and a
button's focus ring thicken with every other line. The row is your content, and
answers the tier itself.

Under [reduced motion](../tokens.md#motion):

- A row the app opens or puts back arrives at once.
- On a full swipe the outermost action holds the strip at once.
- The tick of a full swipe or a tapped action appears whole and does not draw
  itself.
- Icons and labels fade without growing.
- The give past the last resting place is off.

A drag is unchanged: the row follows the finger at every setting. After the finger
lifts it settles on a short tween, not a spring.
