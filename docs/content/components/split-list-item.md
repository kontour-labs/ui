# `SplitListItem`

**Two rows of a list, side by side, as one row.** Each half is a
[`ListItem`](list-item.md) with its own press, selection and focus. The two are
joined as the rows of a group are, with a hairline between them and the corners
that face each other cut square. In a [`ListSection`](list-section.md) it is one
row among the others, and takes its outside corners from `position` as they do.

<!--sample:SplitListItemBasics-->
```kotlin
var saved by remember { mutableStateOf(false) }

// A stop, and beside it the one thing to do with it: two rows joined into
// one, each its own control, the square as wide as the row is tall.
SplitListItem(split = ListItemSplit.AutoSquare) {
    start(onClick = { /* open the stop */ }) {
        leading { +Tabler.Outline.Train }
        +"Perth Underground"
        supporting { +"Platform 2 · Joondalup line" }
    }
    end(
        onClick = { saved = !saved },
        selected = saved,
        role = Role.Checkbox,
        contentDescription = "Save Perth Underground",
    ) {
        leading { +Tabler.Outline.Star }
    }
}
```

<!--sample:SplitListItemBasics-->
```svelte
<script lang="ts">
	import { Icon, ListItem, SplitListItem } from '@kontour-labs/ui';
	import { IconStar, IconTrain } from '@tabler/icons-svelte-runes';

	let saved = $state(false);
</script>

<!-- A stop, and beside it the one thing to do with it: two rows joined into
	one, each its own control, the square as wide as the row is tall. -->
<SplitListItem split="autoSquare">
	<ListItem
		label="Perth Underground"
		supporting="Platform 2 · Joondalup line"
		onclick={() => openStop('Perth Underground')}
	>
		{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
	</ListItem>
	<ListItem
		role="checkbox"
		selected={saved}
		aria-label="Save Perth Underground"
		onclick={() => (saved = !saved)}
	>
		{#snippet leading()}<Icon icon={IconStar} />{/snippet}
	</ListItem>
</SplitListItem>
```

**`split` says how the width is shared**, from a few presets or a ratio of your
own.

<!--svelte-->
In Svelte `split` is a word, or two numbers: `'halves'`, `'autoSquare'`,
`'squareAuto'`, `'twoToOne'`, `'oneToTwo'`, or `{ start: 3, end: 1 }` for
three quarters and a quarter. The two halves are the `ListItem`s inside it, the start
half first.
<!--/svelte-->

| `split` | The start half | The end half | For |
|---|---|---|---|
| `ListItemSplit.Halves` | half | half | two of a kind: Wi-Fi and Bluetooth, arrivals and departures |
| `ListItemSplit.AutoSquare` | the rest | a square | a row and the one action that belongs to it: a contact and its call, a stop and its star |
| `ListItemSplit.SquareAuto` | a square | the rest | the same, the action first |
| `ListItemSplit.TwoToOne` | two thirds | one third | a thing and a short fact about it: a route and its next service |
| `ListItemSplit.OneToTwo` | one third | two thirds | the same, the other way round |
| `ListItemSplit.ratio(3f, 1f)` | three quarters | a quarter | anything else |

**A square is as wide as the row is tall**, and grows with it. A start half that
wraps to two lines makes a taller row and a wider square, and the words beside it
make room. The square centres what it is given, so use it for a glyph or a word or
two. A square with only a glyph needs a name of its own, or a screen reader has
nothing to call it.

**Both halves are always as tall as the taller one**, so the seam runs the full
height of the row.

<!--compose-->
Each half takes what a `ListItem` takes for its own press, selection and colours:
`enabled`, `onClick`, `selected`, `role`, `containerColour` and `contentColour`.
It takes a `ListItem`'s builder for what it says: `+` is the label, and `leading`,
`supporting`, `overline` and `trailing` read as they do on any row.
<!--/compose-->

A half that nothing happens to when it is pressed is not a control, and its words are
content, as a row's are.

In a [`ListGroup`](list-item.md) a split row's corners are worked out as every other
row's are:

```svelte
<ListGroup>
	<ListItem label="Notifications" />
	<SplitListItem split="halves">
		<ListItem label="Wi-Fi" onclick={openWifi} />
		<ListItem label="Bluetooth" onclick={openBluetooth} />
	</SplitListItem>
</ListGroup>
```

```kotlin
ListGroup {
    item("Notifications") { … }
    split(ListItemSplit.Halves) {
        start(onClick = ::openWifi) { +"Wi-Fi" }
        end(onClick = ::openBluetooth) { +"Bluetooth" }
    }
}
```

In [`SwipeActions`](swipe-actions.md), a split row slides as one row. The actions
belong to the pair and come out beside its end half, as they would beside any
row's edge. Each half keeps its own press, and a drag that starts on either one
swipes the pair.

<!--svelte-->
In Svelte, put the `SwipeActions` round the pair. In a group it takes the group's
corners by itself, as the pair does:

```svelte
<SwipeActions end={[remove]}>
	<SplitListItem split="autoSquare">
		<ListItem label={stop.name} onclick={() => open(stop)} />
		<ListItem aria-label="Save {stop.name}" onclick={() => save(stop)}>
			{#snippet leading()}<Icon icon={IconStar} />{/snippet}
		</ListItem>
	</SplitListItem>
</SwipeActions>
```
<!--/svelte-->

<!--compose-->
Give `SwipeActions` the pair's `shape`, as for any row in a group, so it clips as the
pair is drawn:
<!--/compose-->

```kotlin
SwipeActions(
    end = listOf(delete),
    shape = position.shape(ListItemDefaults.Shape, ListItemDefaults.InnerCorner, Orientation.Vertical),
) {
    SplitListItem(split = ListItemSplit.AutoSquare, position = position) {
        start(onClick = { open(stop) }) { +stop.name }
        end(onClick = { save(stop) }, contentDescription = "Save ${stop.name}") {
            leading { +Tabler.Outline.Star }
        }
    }
}
```

---

## Accessibility

A split row is two stops. Each half is a row of its own, named by its words and
announced with its own role and state. They come in reading order, the start half
first, which is the right-hand one in a language read right to left. A half that
is only a glyph says nothing on its own, so give it a name.

<!--compose-->
That is its `contentDescription`.
<!--/compose-->

<!--svelte-->
In Svelte that is its `aria-label`.
<!--/svelte-->

Each half has the touch target, focus ring and press feedback of a
[`ListItem`](list-item.md). A press on one never shows on the other.

At high contrast each half takes the edge a row takes, so the seam between them
stays visible. A selected half is outlined in the accent, as a selected row is.
Nothing in a split row moves on its own, so reduced motion changes nothing here.
