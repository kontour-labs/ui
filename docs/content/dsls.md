# Slots, and the `+` that keeps them short

<!--compose-->

Every component in this library takes its **content** as slots, not as strings. There
is no `label: String` to fall back to.

The rule is about content. Three kinds of `String` are not content, and stay for these
reasons:

| | Example | Why |
|---|---|---|
| **Chrome** | `TextField.label`, `Select.placeholder` | Animates between two positions, becomes the control's accessible name, and has nowhere to put a composable |
| **A projection** | `Avatar.name`, `Select.optionLabel` | Not drawn as given. It derives the initials and the stable colour index, or turns one of your objects into a row |
| **An announcement** | `SwipeToDismiss.label`, `LoadingOverlay.label` | Reaches an API that accepts only a `String`: `contentDescription`, `onClickLabel`, `CustomAccessibilityAction`, `stateDescription` |

The third is deliberate. Where text is both **drawn and announced**, one `String` makes
the two agree. With a slot plus a name, a caller could write a swipe background that
says *Delete* and announces *Archive*, and the single parameter makes that
accessibility bug impossible. `InputChip.removeLabel` is a `String` for a related
reason.

Everything else is a slot.

```kotlin
Button(onClick = ::save) { +"Save" }

ListItem(onClick = { open(stop) }) {
    +stop.name
    supporting { +stop.detail }
    leading { +Tabler.Outline.Bus }
    trailing { Switch(saved, onCheckedChange = ::save) }
}
```

## Why slots at all

A `String` cannot carry a second colour, an inline tag or an `AnnotatedString`. A
component that takes one grows a parallel slot beside it the first time anybody needs
any of those, and then has two vocabularies in one signature. `ListItem` had reached
three strings and two slots. The settings row that has since become `SelectionRow` had
a `value: String?` whose only job was to build a default for its `trailing` slot.

Slots make call sites longer. The `+` makes them short again.

---

## The `+` vocabulary

Inside any slot, `+` takes four things and nothing else:

| | becomes |
|---|---|
| `String` | `Text`, in the slot's style |
| `AnnotatedString` | `Text`, its spans merged over the slot's style |
| `ImageVector` | `Icon`, decorative, at the slot's size |
| `Painter` | `Icon`, decorative, at the slot's size |

For anything else, write a composable. A slot takes those too:

```kotlin
Button(onClick = ::save) {
    +Tabler.Outline.Check
    +"Save"
    if (count > 0) Badge(count)          // ordinary composable, same block
}
```

### Style comes from the slot, not the call site

`+"…"` never says how to draw itself. Each slot wraps its content in
`ProvideTextStyle` and `ProvideContentColour`. So the same words are `bodySmall` and
muted under a row's supporting line, and in the button's own label style inside a
button.

It follows that **a component's own text styling lives in the component**, not in
its `Text` calls. When you add a region, provide its style around the slot. Don't pass
`style =` to something inside it.

### `+icon` is decorative

It takes no content description, because the text beside it is the accessible
name, and a screen reader announcing both says everything twice. For an icon that
is the only thing saying what something is, use `icon(image, contentDescription)`.
If you need that often, the component probably wants a real `contentDescription`
parameter instead.

### One sharp edge

The unary `+` binds tighter than the binary one, so a long string split across lines
does not compile without brackets:

```kotlin
supporting { +"Perth Underground will be taken off " +      // ✗ unaryPlus(…).plus(…)
    "your home screen." }

supporting { +("Perth Underground will be taken off " +     // ✓
    "your home screen.") }
```

---

## Two kinds of scope, one spelling

You can't see which one a component uses at the call site. The difference matters only
when you are writing a component.

**Emitting.** `Button`, `Chip`, `Tag`, `ChatBubble`, `Callout`, and a `Dialog`'s or
`Popover`'s `title` emit: anything whose content is a single run of things. The slot is
a normal `@Composable` lambda and `+` emits where it is written. The scope extends the
layout scope the lambda already had (`RowContentScope : RowScope`), so
`Modifier.weight` still means what it did.

**Collecting.** `ListItem`, `Banner`, `TopBar`, `MenuItem`, `SheetHeader`,
`TimelineItem`, and the readouts of `Gauge`, `Meter` and `Knob` collect: anything with
more than one region. Content cannot run where it is written, because a row's label
belongs inside a `Column` inside a `Row`, next to a leading slot declared after it. So
the builder is a plain lambda that records what goes where, and the component composes
the regions in the order the layout wants.

`TopBar` shows why. `TopBarStyle.Large` renders the title **twice**, at two type
scales: small and fading in, large and sliding out. A slot that emitted where it was
written could only ever be in one of them.

Most collecting builders are not composable. You cannot call a composable or read
`Theme` in the builder itself, only inside the slots it gives you. Compose's own
`LazyListScope` works the same way.

`ListGroup`, `KeyValueList`, `Stat` and the readouts of `Gauge`, `Meter` and
`Knob` are the exceptions, because what goes in them is mostly formatted values. Their
builders are composable, so `item("Updated", Theme.formats.date(updated))` and
`value(Theme.formats.currency(total, "AUD"))` read the theme where they are written.
All are `inline`, as `Column` is, which makes that safe: the builder is part of the
caller's composition and not a group of its own, so a value it reads never goes stale.
`listGroup` in a `LazyColumn` runs where the list's builder does, which is not
composable.

A **formatter** is not a builder. `valueLabel` and `stateDescription` on a slider,
`optionLabel` on a select and `tickLabel` on a gauge are each a plain `(T) -> String`,
called with a value whenever one needs words. Some of those calls happen while drawing,
where nothing composable can run. Read the theme once, outside, and the lambda captures
it:

```kotlin
val formats = Theme.formats
Slider(value, onValueChange, valueLabel = { formats.percent(it.toDouble()) })
```

**A bare `+` fills the component's primary text**, the region a one-line call means: a
row's label, a banner's message, a state screen's title, a stat's label, a readout's
figure. Those have different names because they are different things, and the
[word table](../building/contributing.md#the-words) keeps them apart: a `label`
names a control, a `title` heads a region, a `message` is prose.

### Which components take it

`+` belongs where a component's content is nearly always the same kind of thing in the
same style. The component can then own the style, and the call site writes only the
words:

| Component | Region | Style it gets |
|---|---|---|
| `ChatBubble` | the message; `meta` | `bodyMedium`; `labelSmall`, faint |
| `Callout` | the aside | `bodySmall`, in the tone's colour |
| `TimelineItem` | `+` the stop; `supporting`, `overline`, `trailing` | `titleSmall`; `bodySmall`, muted |
| `Dialog`, `Popover` | `title` | `titleLarge`, `titleSmall`; a heading |
| `Gauge`, `Meter`, `Knob` | `+` the figure; `label` | sized by the component; `labelSmall`, muted |
| `ListItem`, `SelectionRow` | `trailing` | `bodyMedium`, muted |

It stays out of bodies that can hold anything, such as a `Card`, a `Dialog`'s or a
sheet's content, or an `Accordion`'s panel. It also stays out of holders of controls,
such as a `Toolbar` or a `TopBar`'s actions, where the thing inside sets its own style.

---

## The shorthands

On top of the slots, a few scopes have a handful of small functions for the shape you
write most often.

```kotlin
DropdownMenu(visible = open, onDismissRequest = { open = false }) {
    section("This stop")
    item("Share", leadingIcon = Tabler.Outline.Share, shortcut = "⌘S") { share(stop) }
    item("Copy stop ID", leadingIcon = Tabler.Outline.Copy) { copy(stop.id) }
    divider()
    item("Remove favourite", leadingIcon = Tabler.Outline.Trash, destructive = true) {
        remove(stop)
    }
}
```

These take strings on purpose: a shorthand is for the common shape, and the common
shape is text. They build through the slot API underneath.

`Modifier.tooltip` is a shorthand too. It is the brief form of the `Tooltip` component,
and takes a `String` where the component takes a slot, because a modifier has no
composition position to hang a slot on.

### The scopes that *do* offer both

`StatScope` and `KeyValueScope` take a `String` **and** a slot for the same region,
where `ListItemScope` does not. The reason is the announcement rule again.

Both components merge their whole block into a single announcement: `Stat` draws
`semantics(mergeDescendants = true) { contentDescription = … }`. The drawn nodes then
stop speaking for themselves, and the scope has to collect the words in speaking order.
`value("12")` contributes "12". `value { +"12" }` cannot, so say the words with
`announcement()`:

```kotlin
Stat {
    value("12")            // drawn and spoken
    +"Stops away"
}

Stat {
    value { Countdown(arrivesAt) }   // drawn only…
    +"Until departure"
    announcement("4 minutes until departure")   // …so say it explicitly
}
```

`ListItemScope`, `BannerScope` and `StateScope` merge nothing, so their drawn text
speaks for itself and they need no `String` overload. A scope offers one only when its
component merges.

### They do not replace anything

Each scope **extends the receiver the content lambda already had**, so every
component still works inside it, unchanged:

| Scope | Extends | Used by |
|---|---|---|
| `MenuScope` | `ColumnScope` | `DropdownMenu`, `AnchoredDropdownMenu`, `SubMenu` |
| `NavScope` | Nothing | `NavBar` (as `NavBarScope`), `NavRail`, `ModalNavRail`, `NavigationSuiteScaffold` |
| `ListGroupScope` | Nothing | `ListGroup`, `LazyListScope.listGroup` |
| `DialogActionsScope` | Nothing | `Dialog`'s `actions` |

```kotlin
DropdownMenu(visible = open, onDismissRequest = { open = false }) {
    item("Share") { share(stop) }

    // Not in the shorthand — nothing here takes a modifier. Use the component.
    MenuItem(onClick = ::pin, modifier = Modifier.testTag("pin")) { +"Pin" }
}
```

**No shorthand takes a `modifier`**, which keeps them small. When a row needs one, use
the component, in the same scope.

---

## What each shorthand is actually for

Each one prevents a specific mistake.

### `MenuScope` — the menu that stays open

`MenuItem` cannot close the menu it is in. Written by hand, every row is:

```kotlin
MenuItem(onClick = { open = false; share(stop) }) { +"Share" }
```

A row that forgets leaves a menu hanging over the screen it just navigated away from.
`item` does the dismiss for you, and closes first. An action that navigates takes the
composition with it, and a dismiss queued behind it never runs.

Use `closeOnClick = false` for a row the user is likely to press again, like a filter
toggle. `submenu` closes the whole stack and not just itself, for the same reason.
`actionRow { action(label, icon) { } }` is the row of two to four buttons across the
top, and closes the menu the same way `item` does.

### `ListGroupScope` — the corners

In a group of rows, the first rounds its top, the last rounds its bottom, and the rest
are square. By hand that is index arithmetic at every call site:

```kotlin
val positions = listPositions(stops.size)          // the bit people forget
stops.forEachIndexed { index, stop ->
    ListItem(position = positions[index], …) { +stop.name }
}
```

```kotlin
ListGroup {                                        // the same thing, counted for you
    stops.forEach { item(it.name, supporting = it.detail) { open(it) } }
}
```

If the positions are wrong, the group has two rounded rows in the middle of it, which
looks like a rendering fault.

Inside a `LazyColumn`, use `listGroup`, with the group's hairline as the list's
arrangement:

```kotlin
LazyColumn(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.Spacing)) {
    item { SectionHeader { +"Saved places" } }
    listGroup(savedPlaces, key = { it.id }) { place ->
        item(place.name, supporting = place.detail, icon = Tabler.Outline.Bus) {
            open(place)
        }
    }
}
```

For a group under a heading, such as a settings section or a letter of an A–Z, use
[`listSection`](components/list-section.md#in-a-lazy-list-listsection). It draws the
heading and the gaps as well, and gives each row its position.

The row content stays lazy: a row scrolled off screen is not composed. The builder runs
for every element up front, because the first row cannot know it is first until something
has counted the rest. That suits the lists this is for, and is wrong for a list of
thousands.

### `NavScope` — one tree, four surfaces

The same destinations are a bar on a phone, a rail on a tablet and a sidebar on a
desktop. By hand that is three copies of them, kept in step. A `NavScope` is written
once and each surface draws it its own way: a `group` is a menu in a bar and a
disclosure in a sidebar, and a `section` is inline in a bar and a title in a sidebar. A
destination inside a group inside a section is still a destination. It reports its
selection to the travelling marker through a composition local, not through its parent,
so nesting changes only the indent.

```kotlin
NavRail(expanded = true) {
    item(tab == Home, { go(Home) }, key = Home, icon = Tabler.Outline.Home) { +"Home" }
    section("Saved") {
        item(tab == Favourites, { go(Favourites) }, key = Favourites, icon = Tabler.Outline.Star) { +"Favourites" }
        group(open, { open = it }, key = "routes", icon = Tabler.Outline.Route, header = { +"Routes" }) {
            item(route == "950", { go("950") }, key = "950", icon = null) { +"950" }
        }
    }
}
```

**Its label is `+"Stops"` and collects a `String`**, unlike a slot. It is drawn where
there is room and announced where there is not, as in a bar's circles or a collapsed
rail's icons, and an announcement is a `String` (see the table at the top). It is
required for the same reason.

---

## One verb: `item`

Every builder scope calls its child `item`, whatever the component draws: a menu row, a
drawer destination, a button in a group, a key-and-value pair. So you can write a line
without checking which component you are inside. There used to be four names for this
(`item`, `row`, `action`, `destination`). `action` was a poor one, because it already
means a content region holding a button, in `BannerScope` and `StateScope`.

`ListGroupScope` has an `item` overload that gives you the position, so a row that has
outgrown the shorthand does not have to leave the group:

```kotlin
ListGroup {
    item("Notifications") { … }
    item { position ->
        ListItem(position = position, onClick = ::signOut) { +"Sign out" }
    }
}
```

That overload lets the other shorthands stay small. It is not a verb of its own,
because a group holds items either way.

Three shorthands are named for the row they draw, because the row is a different
component:

- `setting` is a `SelectionRow` that opens a choice.
- `split` is a `SplitListItem`, two rows side by side as one.
- `field` is a `TextFieldListItem`, a row you type into.

```kotlin
ListGroup {
    setting("Units", value = "Metric", icon = Tabler.Outline.Ruler) { openUnits() }
    split(ListItemSplit.Halves) {
        start(onClick = ::openWifi) { +"Wi-Fi" }
        end(onClick = ::openBluetooth) { +"Bluetooth" }
    }
    field(nickname, label = "Nickname")
}
```

---

## What this cost, and what pays for it

`ListItem(label = "…")` could not produce a row without an accessible name.
`ListItem { leading { +icon } }` can, so the type system guarantees less than it did.
A contract assertion makes up for it: every component declaring a role must announce a
non-empty name.

The trade, and how the DSLs are tested, are in
[`building/testing.md`](../building/testing.md#what-the-slot-conversion-cost-and-what-pays-for-it).

<!--/compose-->

<!--svelte-->

In Svelte there is no `+` and no builder. A component takes its content as its
children, a string or a snippet for each region it has, and child components where
Compose has a builder's `item`.

<!--sample:SlotsBasics-->
```svelte
<script lang="ts">
	import { Button, Icon, ListItem, Switch } from '@kontour-labs/ui';
	import { IconBus, IconCheck } from '@tabler/icons-svelte-runes';

	let saved = $state(true);
</script>

<!-- What goes between the tags is the button's content. -->
<Button onclick={plan}>
	<Icon icon={IconCheck} />
	Save
</Button>

<!-- A string where words will do, and a snippet where they won't. -->
<ListItem label="Perth Underground" supporting="Platform 2">
	{#snippet leading()}<Icon icon={IconBus} />{/snippet}
	{#snippet trailing()}<Switch bind:checked={saved} aria-label="Saved" />{/snippet}
</ListItem>
```

## A string or a snippet

A region such as `label`, `supporting`, `title` or `trailing` is a `Slot`: a string
where words will do, and a snippet where they won't. A string can't carry a second
colour or a tag, and a snippet for every line of words is long, so each takes both.

**The style comes from the region, not from what is in it.** The same words are small
and muted in a row's `supporting`, and in the button's own style in a button. The
component sets the type and the colour round the region, and they are inherited. An icon
takes its size and colour the same way. When you write a component, style the region and
not the `Text` inside it.

**An icon beside words is decorative**, and a screen reader isn't told of it. An icon
alone needs a name: an `IconButton` takes an `aria-label`.

A few things take only a string, because they aren't only drawn. A field's `label` is
also its accessible name, an `Avatar`'s `name` is what its initials and its colour come
from, and a `LoadingOverlay`'s `label` is announced. Where one string is both drawn and
spoken, the two can't disagree.

### Where the words have to be said as well

`Stat` and `KeyValueItem` are read as one sentence, made from their strings. A snippet
has no words to take, so say them in `announcement`:

<!--sample:SlotsAnnouncement-->
```svelte
<script lang="ts">
	import { AnimatedCounter, Stat } from '@kontour-labs/ui';

	let { minutes }: { minutes: number } = $props();
</script>

<!-- Drawn and spoken. -->
<Stat value="12" label="Stops away" />

<!-- Drawn only, so say it. -->
<Stat label="Until departure" announcement="{minutes} minutes until departure">
	{#snippet value()}<AnimatedCounter value={minutes} />{/snippet}
</Stat>
```

## Child components

<!--sample:SlotsMenu-->
```svelte
<script lang="ts">
	import { DropdownMenu, IconButton, MenuDivider, MenuItem, MenuSectionHeader } from '@kontour-labs/ui';
	import { IconCopy, IconDots, IconShare, IconTrash } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<span>
	<IconButton icon={IconDots} aria-label="More" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = true)} />
	<DropdownMenu bind:visible={open} aria-label="More">
		<MenuSectionHeader title="This stop" />
		<MenuItem label="Share" leadingIcon={IconShare} shortcut="⌘S" onclick={share} />
		<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={copy} />
		<MenuDivider />
		<MenuItem label="Remove favourite" leadingIcon={IconTrash} destructive onclick={remove} />
	</DropdownMenu>
</span>
```

Each is an ordinary component, so it takes a `class` and any attribute, and anything
else can go beside it. Two of them know what they are in, and each prevents a mistake:

- **A `MenuItem` closes its menu**, and closes it first, so that what it does can move
  the focus or the page. Use `closeOnClick={false}` for a row likely to be pressed
  again, such as a filter. In a `SubMenu` it closes the whole stack.
- **A `NavItem` draws itself for what holds it**: a circle in a bar, a row in a
  sidebar. The same `NavItem`, `NavGroup` and `NavSection` go in a `NavBar`, a
  `NavRail`, a `ModalNavRail` or a `NavigationSuiteScaffold`, so the destinations are
  written once.

<!--sample:SlotsNavigation-->
```svelte
<script lang="ts">
	import { NavGroup, NavItem, NavRail, NavSection } from '@kontour-labs/ui';
	import { IconHome, IconRoute, IconStar } from '@tabler/icons-svelte-runes';

	let open = $state(true);
</script>

<NavRail expanded>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSection title="Saved">
		<NavItem label="Favourites" icon={IconStar} href="/favourites" />
		<NavGroup label="Routes" icon={IconRoute} bind:expanded={open}>
			<NavItem label="950" href="/routes/950" />
		</NavGroup>
	</NavSection>
</NavRail>
```

A destination's `label` is a string, because it is drawn where there is room and
spoken where there isn't.

**The rows of a group are shaped by where they are**: the first rounds its top, the last
its bottom, and the rest are square. Put them in a `ListGroup`, or a
[`ListSection`](components/list-section.md) for a title over them, and each works that
out for itself. The rows are components too, and a list of them is an `{#each}` with a
key:

```svelte
<ListGroup>
	{#each stops as stop (stop.id)}
		<ListItem label={stop.name} supporting={stop.detail} href="/stops/{stop.id}" />
	{/each}
	<SplitListItem split="halves">
		<ListItem label="Wi-Fi" onclick={openWifi} />
		<ListItem label="Bluetooth" onclick={openBluetooth} />
	</SplitListItem>
	<TextFieldListItem label="Nickname" bind:value={nickname} />
</ListGroup>
```

A row that opens onto more rows, an
[`ExpandingListItem`](components/expanding-list-item.md), holds them the same way.
[Patterns](patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own) has the whole
list.

## A value as words

`valueLabel` on a slider and `optionLabel` on a select are functions from a value to a
string. Read the theme once, as the component is set up, and use it inside:

```svelte
<script lang="ts">
	const theme = useTheme();
</script>

<Slider bind:value={opacity} valueLabel={(value) => theme.formats.percent(value)} aria-label="Opacity" />
```

<!--/svelte-->
