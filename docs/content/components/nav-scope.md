# `NavScope`

*Also on this page: `NavLabelScope`, `NavColours`, `NavDefaults`.*

The destinations of a navigation surface, written once. A [`NavBar`](nav-bar.md), a
[`NavRail`](nav-rail.md), a [`ModalNavRail`](modal-nav-rail.md) and a
[`NavigationSuiteScaffold`](navigation-suite-scaffold.md) all take the same content,
so changing surface at a breakpoint needs no second copy of it.

<!--sample:NavScopeBasics-->
```kotlin
var here by remember { mutableStateOf("home") }

// Written once, drawn by whichever surface it is in. Each destination says
// whether it is selected, has a key of its own, and a label a screen reader
// hears wherever only its icon is drawn.
NavBar {
    item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
    item(
        selected = here == "alerts",
        onClick = { here = "alerts" },
        key = "alerts",
        icon = Tabler.Outline.Bell,
        badge = { Badge(count = 3) },
    ) {
        +"Alerts"
    }
}
```

<!--sample:NavScopeBasics-->
```svelte
<script lang="ts">
	import { Badge, NavBar, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconStar } from '@tabler/icons-svelte-runes';
</script>

<!-- Written once, drawn by whichever surface it is in. Each destination works
     out from the page's address whether it is selected, and has a label a
     screen reader hears wherever only its icon is drawn. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
	<NavItem label="Alerts" icon={IconBell} href="/alerts">
		{#snippet badge()}<Badge count={3} />{/snippet}
	</NavItem>
</NavBar>
```

<!--svelte-->
In Svelte there is no scope to open: the destinations are the components `NavItem`,
`NavSection`, `NavGroup`, `NavDivider` and `NavMore`, written in any of the four.
<!--/svelte-->

What each draws depends on the surface it is in:

| | a bar | a collapsed rail | an expanded or modal rail |
|---|---|---|---|
| An item | an icon, and its label if the bar has them | an icon | a row |
| A section | nothing: its items are inline | a hairline | a title over its items |
| A group | the same, and opens a menu of its children | an icon that opens a menu beside the rail | a row that opens and closes its children below it |
| A divider | nothing | a hairline | a hairline |
| More | a "More" item that opens a menu of its children | its children, inline | its children, inline |

**Each one draws where it is written**, as a menu's items do. The destinations can
come from state, a loop or a translation like any other content, and a condition can
add or remove one.

**Selection is per destination.** Each one says whether it is where the app is.
There is no selected index, which would shift whenever a destination came or went.

<!--svelte-->
In Svelte a destination with an `href` works that out from the page's address, under
[`KontourKit`](navigation.md). It is current on its own page and on everything under
it, or with `match="page"` on that page alone. One that isn't a page takes
`selected` and `onclick`.
<!--/svelte-->

**Every destination has a `key`**, which identifies it to the selection marker. No
two in one surface may share one: a duplicate throws. The key is a value of yours,
such as a route or an id. Avoid using the label, which changes with the language.

<!--svelte-->
In Svelte the `key` is the `href` if you leave it out, so a link needs none.
<!--/svelte-->

**Every destination has a label**, and it is required. It is drawn where there is
room and announced where there is not, so it is a string and not a content slot. The
icon is optional. Without one, the label's initial is drawn wherever the label is
hidden, and nothing is drawn where the label shows. That suits a long text index
like this site's.

<!--compose-->
The label is written `+"Stops"`: see [announcements](../dsls.md). `icon = null` is a
destination without an icon.
<!--/compose-->

**A group carries the marker while its selected destination is hidden**, in a
collapsed run or in a menu that is not open, so the surface always shows where you
are. You set its `expanded`. An app nearly always wants the group holding the
current page open, but the component can't know which that is.

`badge` is a slot for a `Badge`, with a count, or without one for a dot. It is drawn
on the icon's corner and announced as part of the destination.

`trailing` is a slot at the end of the row, for a word or a count that reads better
beside the label than on the icon: a car awaiting another owner's answer, or a
cart's count. It is drawn only where there is a row, which is in a rail wide enough
for labels and in a group's menu, and it fades in with the label as a rail widens. A
bar or a collapsed rail leaves it out, so give the item a `badge` dot as well when
the state matters there too.

```kotlin
item(here == "prado", { open("prado") }, key = "prado", icon = Tabler.Outline.Car,
    badge = { Badge() },
    trailing = { Tag(tone = Tone.Warning) { +"Waiting" } }) { +"The Prado" }
```

<!--sample:NavItemTrailing-->
```svelte
<script lang="ts">
	import { Badge, NavItem, NavRail, Tag } from '@kontour-labs/ui';
	import { IconCar } from '@tabler/icons-svelte-runes';
</script>

<NavRail expanded>
	<NavItem label="The Prado" icon={IconCar} href="/cars/prado">
		{#snippet badge()}<Badge />{/snippet}
		{#snippet trailing()}<Tag tone="warning">Waiting</Tag>{/snippet}
	</NavItem>
</NavRail>
```

If they don't both fit, the label is cut with an ellipsis before the slot is.

**More is for destinations a bar has no room for.** In a bar it is a group with the
library's three dots and the theme's "More", and opens a menu of them. A rail has
room, so it draws them in line where it is written. See
[`NavBar`](nav-bar.md#more-than-a-bar-has-room-for).

### How selection is shown

A single marker travels to the current destination: round the whole item in a bar, and round
the row in a rail. The icon and label are tinted as well, because selection by
colour alone fails WCAG 1.4.1. Every surface, the tab bar and the segmented control
use the same `SelectionIndicatorBox`, so they behave alike. Under reduced motion the
marker snaps and cross-fades instead of travelling.

The selected destination's icon grows a little as the marker arrives. A badge is
placed against the glyph, not the touch target, so it sits on the icon.

### Colours

`NavColours` has a surface's `container`, an unselected destination's `content`
(muted, as secondary text is), the `indicator` behind the selected one, that
destination's `selectedContent`, and `contentDisabled`. If you leave out
`selectedContent`, it is worked out from `indicator`, so what is on a marker of your
own colour stays readable.

---

## Accessibility

<!--compose-->
Destinations are `Role.Tab` inside a `selectableGroup()`, so a screen reader
announces "2 of 4" and not four unrelated buttons. A label hidden by the surface is
the destination's description. `contentDescription` replaces it where a word does
not say where the destination goes.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`, as a browser's screen reader expects of a site's navigation. A label
hidden by the surface is still the destination's name. An `aria-label` replaces it
where a word does not say where the destination goes.
<!--/svelte-->

A `trailing` slot is read after the label: "The Prado, Waiting". While a rail is too
narrow to show the label, the slot is hidden from a screen reader along with the
row's label, and the `badge` speaks for it.

<!--compose-->
A group is a `Role.Button`, not a destination. As a disclosure it says whether it is
expanded, and in a bar or a narrow rail it opens a menu. A disclosure taps the
haptics as an `Accordion` does. A destination and a menu opening are silent.
<!--/compose-->

<!--svelte-->
In Svelte a group is a button that says whether it is expanded. In a bar or a narrow
rail the button opens a menu. Opening the group in place taps the haptics as an
`Accordion` does. A destination and a menu opening are silent.
<!--/svelte-->

At high contrast the marker behind the selected destination gains an accent edge
round its tint, in a bar and in a rail. A rail's section hairlines and dividers are
drawn thicker.

Under reduced motion the marker does not travel to a new destination: it goes at
once and fades up where it lands. The selected icon's small growth and a group's
chevron settle without overshoot, and a group's menu fades in place. A disclosure
group's children take their room at once and fade in.
