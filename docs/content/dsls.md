# Slots, and the `+` that keeps them short

<!--compose-->

Every component in this library takes its **content** as slots rather than as
strings. That is the whole API; there is no `label: String` to fall back to.

The rule is about **content**, and three kinds of `String` are not content. Each
survives on purpose, and each is a different reason:

| | Example | Why |
|---|---|---|
| **Chrome** | `TextField.label`, `Select.placeholder` | Animates between two positions, becomes the control's accessible name, and has nowhere to put a composable |
| **A projection** | `Avatar.name`, `Select.optionLabel` | Not drawn as given — it derives the initials and the stable colour index, or turns one of *your* objects into a row |
| **An announcement** | `SwipeToDismiss.label`, `LoadingOverlay.label` | Reaches an API that accepts only a `String` — `contentDescription`, `onClickLabel`, `CustomAccessibilityAction`, `stateDescription` |

The third is the one worth stating carefully, because it looks like a miss and
is not. Where text is both **drawn and announced**, one `String` makes the two
agree by construction. Split it into a slot plus a name and a caller can write a
swipe background that says *Delete* and announces *Archive* — a class of
accessibility bug the single parameter makes impossible. `InputChip.removeLabel`
argues the same case from the other direction.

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

A `String` cannot carry a second colour, an inline tag, an `AnnotatedString`, or
whatever the design wants next. So a component that takes one grows a parallel
slot beside it the first time anybody needs any of those, and then has two
vocabularies in one signature. `ListItem` had reached three strings and two
slots. The settings row that has since become `SelectionRow` had a
`value: String?` whose entire job was to build a default for its `trailing`
slot.

Slots cost brevity, which is why Material call sites run long. The `+` is what
buys it back.

---

## The `+` vocabulary

Inside any slot, `+` takes four things and nothing else:

| | becomes |
|---|---|
| `String` | `Text`, in the slot's style |
| `AnnotatedString` | `Text`, its spans merged over the slot's style |
| `ImageVector` | `Icon`, decorative, at the slot's size |
| `Painter` | `Icon`, decorative, at the slot's size |

A fifth overload would be the point at which the call site should be writing a
composable — and it can, because a slot is a slot:

```kotlin
Button(onClick = ::save) {
    +Tabler.Outline.Check
    +"Save"
    if (count > 0) Badge(count)          // ordinary composable, same block
}
```

### Style comes from the slot, not the call site

`+"…"` never says how to draw itself. Each slot wraps its content in
`ProvideTextStyle` and `ProvideContentColour`, so the same character is
`bodySmall` and muted under a row's supporting line, and the button's own label
style inside a button. That is the whole reason it can be one character: there is
nothing left for the call site to decide.

It follows that **a component's own text styling lives in the component**, not in
its `Text` calls. When you add a region, provide its style around the slot rather
than passing `style =` to something inside it.

### `+icon` is decorative

It takes no content description, because the text beside it is the accessible
name and a screen reader announcing both says everything twice. For an icon that
is the only thing saying what something is, use `icon(image, contentDescription)`
— and if you reach for that often, the component probably wants a real
`contentDescription` parameter instead.

### One sharp edge

`+` binds tighter than `+`. A long string split across lines does not compile:

```kotlin
supporting { +"Perth Underground will be taken off " +      // ✗ unaryPlus(…).plus(…)
    "your home screen." }

supporting { +("Perth Underground will be taken off " +     // ✓
    "your home screen.") }
```

---

## Two kinds of scope, one spelling

Which one a component uses is invisible at the call site, and the difference is
worth understanding only when you are writing a component.

**Emitting.** `Button`, `Chip`, `Tag`, `ChatBubble`, `Callout`, and a `Dialog`'s or
`Popover`'s `title` — anything whose content is a single run of things. The slot is a normal `@Composable` lambda and `+` emits where it is
written. The scope extends the layout scope the lambda already had
(`RowContentScope : RowScope`), so `Modifier.weight` still means what it did.

**Collecting.** `ListItem`, `Banner`, `TopBar`, `MenuItem`, `SheetHeader`,
`TimelineItem`, and the readouts of `Gauge`, `Meter` and `Knob` — anything with
more than one region. Content cannot run where it is written: a
row's label belongs inside a `Column` inside a `Row`, next to a leading slot
declared after it. So the builder is a plain lambda that *records* what goes
where, and the component composes the regions in the order the layout wants.

`TopBar` is the clearest case for why. `TopBarStyle.Large` renders the title
**twice** — small and fading in, large and sliding out — at two type scales. A
slot that emitted where it was written could only ever be in one of them.

Most collecting builders are not composable, so you cannot call a composable or
read `Theme` in the builder itself — only inside the slots it hands you. This is
the same shape as Compose's own `LazyListScope`.

`ListGroup`, `KeyValueList`, `Stat` and the readouts of `Gauge`, `Meter` and
`Knob` are the exceptions, because what goes in them is mostly formatted
values: their builders are composable, so
`item("Updated", Theme.formats.date(updated))` and
`value(Theme.formats.currency(total, "AUD"))` read the theme where they are
written. All are `inline`, as `Column` is, which is what makes that safe — the
builder is part of the caller's composition rather than a group of its own, so
a value it reads never goes stale. `listGroup` in a `LazyColumn` runs where the
list's builder does, which is not composable.

A **formatter** is not a builder. `valueLabel` and `stateDescription` on a
slider, `optionLabel` on a select, `tickLabel` on a gauge: each is a plain
`(T) -> String`, called with a value whenever one needs words — some of them
while drawing, where nothing composable can run. Read the theme once, outside,
and the lambda captures it:

```kotlin
val formats = Theme.formats
Slider(value, onValueChange, valueLabel = { formats.percent(it.toDouble()) })
```

**A bare `+` fills the component's primary text** — the region a one-line call
means. A row's label, a banner's message, a state screen's title, a stat's label,
a readout's figure. Those are five different *names* because they are five
different things, and the
[word table](../building/contributing.md#the-words) keeps them apart: a `label`
names a control, a `title` heads a region, a `message` is prose. What is uniform
is which one `+` reaches, not what it is called.

### Which components take it

`+` belongs where a component's content is, nine times in ten, the same kind of
thing in the same style — so the component can own the style, and the call site
writes only the words:

| Component | Region | Style it gets |
|---|---|---|
| `ChatBubble` | the message; `meta` | `bodyMedium`; `labelSmall`, faint |
| `Callout` | the aside | `bodySmall`, in the tone's colour |
| `TimelineItem` | `+` the stop; `supporting`, `overline`, `trailing` | `titleSmall`; `bodySmall`, muted |
| `Dialog`, `Popover` | `title` | `titleLarge`, `titleSmall`; a heading |
| `Gauge`, `Meter`, `Knob` | `+` the figure; `label` | sized by the component; `labelSmall`, muted |
| `ListItem`, `SelectionRow` | `trailing` | `bodyMedium`, muted |

It stays out of bodies that are genuinely anything — a `Card`, a `Dialog`'s or a
sheet's content, an `Accordion`'s panel — and out of holders of controls, like a
`Toolbar` or a `TopBar`'s actions, where the thing inside sets its own style.

---

## The shorthands

On top of the slots, a few scopes carry a handful of small functions for the
shape you write nine times out of ten.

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

These still take strings, and that is deliberate: a shorthand exists for the
common shape, and the common shape is text. They build through the slot API
underneath.

So does `Modifier.tooltip`, which is a shorthand wearing a different hat — the
brief form of the `Tooltip` component, taking a `String` where the component
takes a slot. A modifier has no composition position to hang a slot on, and the
relationship is the same one every scope here has with the component beside it.

### The scopes that *do* offer both

`StatScope` and `KeyValueScope` take a `String` **and** a slot for the same
region, which reads like drift beside `ListItemScope`. It is the announcement
rule again, one level down.

Both components merge their whole block into a single announcement — `Stat`
draws `semantics(mergeDescendants = true) { contentDescription = … }` — so the
drawn nodes stop speaking for themselves and the scope has to collect the words
in speaking order. `value("12")` contributes "12"; `value { +"12" }` cannot, and
that is exactly what `announcement()` is for:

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

`ListItemScope`, `BannerScope` and `StateScope` merge nothing, so their drawn
text speaks for itself and a `String` overload would buy nothing. Whether a
scope offers one is decided by whether its component merges, not by taste.

### They do not replace anything

Each scope **extends the receiver the content lambda already had**, so every
component still works inside it, unchanged:

| Scope | Extends | Used by |
|---|---|---|
| `MenuScope` | `ColumnScope` | `DropdownMenu`, `AnchoredDropdownMenu`, `SubMenu` |
| `NavScope` | — | `NavBar` (as `NavBarScope`), `NavRail`, `ModalNavRail`, `NavigationSuiteScaffold` |
| `ListGroupScope` | — | `ListGroup`, `LazyListScope.listGroup` |
| `DialogActionsScope` | — | `Dialog`'s `actions` |

```kotlin
DropdownMenu(visible = open, onDismissRequest = { open = false }) {
    item("Share") { share(stop) }

    // Not in the shorthand — nothing here takes a modifier. Use the component.
    MenuItem(onClick = ::pin, modifier = Modifier.testTag("pin")) { +"Pin" }
}
```

**No shorthand takes a `modifier`.** That is the rule, and it is what keeps them
small: the moment a row needs one it has outgrown the shorthand, and the
component is right there in the same scope.

---

## What each shorthand is actually for

Not brevity. Each one deletes a specific mistake.

### `MenuScope` — the menu that stays open

`MenuItem` cannot close the menu it is in; it has never been told how. Written
by hand, every row is:

```kotlin
MenuItem(onClick = { open = false; share(stop) }) { +"Share" }
```

and the one that forgets leaves a menu hanging over the screen it just navigated
away from. `item` does the dismiss for you, and closes *first* — an action that
navigates takes the composition with it, and a dismiss queued behind it never
runs.

`closeOnClick = false` for a row the user is likely to press again, like a filter
toggle. `submenu` closes the whole stack rather than just itself, for the same
reason one level up. `actionRow { action(label, icon) { } }` is the row of two to
four buttons across the top, and closes the menu the same way `item` does.

### `ListGroupScope` — the corners

A group of rows is one object with rows in it: the first rounds its top, the last
rounds its bottom, the rest are square. By hand that is index arithmetic at every
call site.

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

Get it wrong and you get a group with two rounded rows in the middle of it, which
reads as a rendering fault rather than as a mistake.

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

For a group under a heading — a settings section, a letter of an A–Z — use
[`listSection`](components/list-section.md#in-a-lazy-list-listsection), which
draws the heading and the gaps as well, and hands each row its position.

The row *content* stays lazy — a row scrolled off screen is not composed — but
the builder runs for every element up front, because the first row cannot know it
is first until something has counted the rest. That is the right trade for the
lists this is for and the wrong one for a list of thousands; a group of thousands
of rows with rounded ends is not a thing anyone wants to look at, so the
constraint and the design agree.

### `NavScope` — one tree, four surfaces

The same destinations are a bar on a phone, a rail on a tablet and a sidebar on a
desktop, and by hand that is three copies of them, kept in step. `NavScope` is
written once and each surface draws it its own way: a `group` is a menu in a bar
and a disclosure in a sidebar, a `section` is inline in a bar and a title in a
sidebar. A destination inside a group inside a section is still a destination —
it reports its selection to the travelling marker through a composition local
rather than through its parent, so nesting changes the indent and nothing else.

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

**Its label is `+"Stops"` and collects a `String`**, unlike a slot: it is drawn
where there is room and announced where there is not — a bar's circles, a
collapsed rail's icons — and an announcement is a `String` (see the table at the
top). It is required for the same reason.

---

## One verb: `item`

Every builder scope calls its child `item`, whatever the component draws — a menu
row, a drawer destination, a button in a group, a key-and-value pair. There were
four names for this once (`item`, `row`, `action`, `destination`), which meant
knowing which component you were inside before you could write a line of it.

`action` was the worst of them, because `action` already means something else
here: a *content region* holding a button, in `BannerScope` and `StateScope`. The
same word for a child and for a region is how a vocabulary stops being one.

`ListGroupScope` takes an overloaded `item` that hands you the position, so a row
that has outgrown the shorthand does not have to leave the group:

```kotlin
ListGroup {
    item("Notifications") { … }
    item { position ->
        ListItem(position = position, onClick = ::signOut) { +"Sign out" }
    }
}
```

That overload is the reason the other shorthands can stay small — and it is an
overload rather than a fifth verb because a group holds items either way.

Three shorthands are named for the row they draw rather than called `item`,
because the row is a different component: `setting` is a `SelectionRow` that
opens a choice, `split` is a `SplitListItem`, two rows side by side as one, and
`field` is a `TextFieldListItem`, a row you type into.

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
`ListItem { leading { +icon } }` can. That is a real regression in what the type
system guarantees, and it was the known price of moving to slots — paid for by a
contract assertion that every component declaring a role must announce a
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
colour or a tag, and a snippet for every line of words is long. So each takes both.

**The style comes from the region, not from what is in it.** The same words are small
and muted in a row's `supporting`, and the button's own style in a button, because the
component sets the type and the colour round the region and they are inherited. An icon
takes its size and colour the same way. When you write a component, style the region
rather than the `Text` inside it.

**An icon beside words is decorative**, and a screen reader isn't told of it. An icon
alone needs a name: an `IconButton` takes an `aria-label`.

A few things are strings and no more, because they aren't only drawn. A field's
`label` is also its accessible name, an `Avatar`'s `name` is what its initials and its
colour come from, and a `LoadingOverlay`'s `label` is announced. Where one string is
both drawn and spoken, the two can't disagree.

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
else can go beside it. Two of them know what they are in, which saves a mistake each:

- **A `MenuItem` closes its menu**, and closes it first, so that what it does can move
  the focus or the page. `closeOnClick={false}` is for a row likely to be pressed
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

**A group of rows is told apart by position**: the first rounds its top, the last its
bottom, and the rest are square. `position={groupPosition(index, count)}` on each row
is all of it. [Patterns](patterns.md#a-list-the-groups-hairline-and-no-gap-of-your-own)
has the whole list.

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
