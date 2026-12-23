# `DropdownMenu`

*Also on this page: `AnchoredDropdownMenu`, `MenuItem`, `MenuDivider`, `MenuSectionHeader`, `SubMenu`, `MenuActionRow`.*

A list of actions off a control. The menu owns the roles, the keyboard traversal and the
shortcut column, so a caller does not rebuild them.

<!--compose-->
The items are a DSL rather than children: `item`, `divider`, `section` and
`submenu`.
<!--/compose-->

<!--svelte-->
In Svelte the rows are components: `MenuItem`, `MenuDivider`, `MenuSectionHeader` and
`SubMenu`. Put the menu and the control it opens from in one element, such as a
`<span>`, and bind `visible`. Choosing a row closes the menu and then runs its
`onclick`. `closeOnClick={false}` leaves it open. A row with an `href` is a link.
<!--/svelte-->

<!--sample:DropdownMenuBasics-->
```kotlin
var open by remember { mutableStateOf(false) }
var order by remember { mutableStateOf(0) }

Box {
    IconButton(
        icon = Tabler.Outline.Dots,
        contentDescription = "More",
        onClick = { open = !open },
    )
    DropdownMenu(visible = open, onDismissRequest = { open = false }) {
        section("This stop")
        item("Share", leadingIcon = Tabler.Outline.Share, shortcut = "⌘S", onClick = { open = false })
        item("Copy stop ID", leadingIcon = Tabler.Outline.Copy, onClick = { open = false })
        item("Set a reminder", enabled = false, onClick = {})
        divider()
        section("Sort departures by")
        item("Departure time", selected = order == 0, onClick = { order = 0 })
        item("Journey length", selected = order == 1, onClick = { order = 1 })
        divider()
        item(
            "Remove favourite",
            leadingIcon = Tabler.Outline.Trash,
            destructive = true,
            onClick = { open = false },
        )
    }
}
```

<!--sample:DropdownMenuBasics-->
```svelte
<script lang="ts">
	import { DropdownMenu, IconButton, MenuDivider, MenuItem, MenuSectionHeader } from '@kontour-labs/ui';
	import { IconCopy, IconDots, IconShare, IconTrash } from '@tabler/icons-svelte-runes';

	let open = $state(false);
	let order = $state('time');
</script>

<!-- Inside the element it opens from. -->
<span>
	<IconButton icon={IconDots} aria-label="More" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)} />
	<DropdownMenu bind:visible={open} aria-label="More">
		<MenuSectionHeader title="This stop" />
		<MenuItem label="Share" leadingIcon={IconShare} shortcut="⌘S" onclick={share} />
		<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={copy} />
		<MenuItem label="Set a reminder" disabled />
		<MenuDivider />
		<MenuSectionHeader title="Sort departures by" />
		<MenuItem label="Departure time" selected={order === 'time'} onclick={() => (order = 'time')} />
		<MenuItem label="Journey length" selected={order === 'length'} onclick={() => (order = 'length')} />
		<MenuDivider />
		<MenuItem label="Remove favourite" leadingIcon={IconTrash} destructive onclick={() => remove('Perth Underground')} />
	</DropdownMenu>
</span>
```

An item can be `selected`, which turns the menu into a single-choice list. Use it for a
sort order, where a separate radio group would be a second control for one decision.

**A row of actions across the top** holds the two to four used most, each an icon over a
word, as in an iOS menu:

```kotlin
DropdownMenu(visible = open, onDismissRequest = { open = false }) {
    actionRow {
        action("Share", Tabler.Outline.Share) { share(stop) }
        action("Copy", Tabler.Outline.Copy) { copy(stop.id) }
        action("Save", Tabler.Outline.Star) { save(stop) }
    }
    item("Report a problem") { report(stop) }
}
```

<!--sample:DropdownMenuActionRow-->
```svelte
<script lang="ts">
	import { Button, DropdownMenu, MenuAction, MenuActionRow, MenuItem } from '@kontour-labs/ui';
	import { IconCopy, IconShare, IconStar } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<span>
	<Button aria-haspopup="menu" aria-expanded={open} onclick={() => (open = !open)}>This stop</Button>
	<DropdownMenu bind:visible={open} aria-label="This stop">
		<MenuActionRow>
			<MenuAction label="Share" icon={IconShare} onclick={share} />
			<MenuAction label="Copy" icon={IconCopy} onclick={copy} />
			<MenuAction label="Save" icon={IconStar} onclick={save} />
		</MenuActionRow>
		<MenuItem label="Report a problem" onclick={report} />
	</DropdownMenu>
</span>
```

Each action is a button that closes the menu as it runs, and a hairline follows the row.
Put the row first. The actions stand on the menu itself, and a press shows where each
one is. `filled` sets each on a sunken ground of its own instead.

<!--compose-->
Outside the builder, `MenuActionRow { }` is the same row, and its actions have to close
the menu themselves.
<!--/compose-->

**On touch a submenu opens in place.** A tap on its row opens it over the row, growing
from the row's height. The row stays on top, and its chevron turns to point down. To go
back, tap the row, or tap the menu around it. The menu underneath draws back a little
and dims, by a shade drawn inside its shape so that its shadow stays round, and a screen
reader stops reaching it. Going back, the submenu folds into its row and fades as it
arrives. Submenus nest the same way. Near the bottom of a menu too short to hold it, the
submenu is moved up to fit.

**With a mouse or the keyboard a submenu opens beside its row** instead, on hover or on
Right. A phone has no room for that.

**Nest menus sparingly.** Two levels is a category. By three, a flat list with section
headers is easier to scan.

**A drag on a menu stays in the menu.** It scrolls a menu that scrolls, with the stretch
or bounce at the ends, and does nothing to one that fits. It never moves what is under
the menu, and nor does the wheel. This holds where an `OverlayHost` sits in a page that
scrolls, such as a card or a pane with a host of its own.

For the same list on a right-click or a long press, use
[`ContextMenuArea`](context-menu-area.md). For content that is not a list of actions,
use [`Popover`](popover.md).

---

## Accessibility

**From the keyboard.** A menu opened from the keyboard puts the focus on its first row
that can be chosen. The keys are then the menu's, and the page underneath never sees
them:

| Key | Does |
|---|---|
| Down, Up | The next or previous row, passing over disabled rows, headings and rules. Past the last row Down goes round to the first, and Up the other way. |
| Home, End | The first or last row that can be chosen. |
| Page Down, Page Up | A list's height, less a row, on or back; stopping at the ends. |
| Letters | The next row whose words begin with what was typed. |
| Enter, Space | Picks the row. |
| Right | Opens a submenu, with the focus on its first row. |
| Left | Closes the submenu, with the focus back on its row. |
| Escape | Closes a submenu, with the focus back on its row; then the menu. |

<!--compose-->
Tab walks the rows in order.
<!--/compose-->

<!--svelte-->
In Svelte Tab closes the menu and goes on from what opened it, as it does from a
desktop's menu.
<!--/svelte-->

In a right-to-left layout, Right and Left swap. Left and Right also walk the action row,
which Up and Down pass through as one row.

**The arrows go round** at the ends, as they do in a menu on the Mac and in WAI-ARIA's
menu pattern, so a key always does something. Every menu in the library follows this
rule, a select's list included. Home and End go to the ends.

**Typing** matches the start of a row's words, ignoring case and accents. Letters typed
within three-quarters of a second of each other are one word, so "pa" goes to *Paste*
and not to a *P* and then an *A*. After a pause the next letter starts again. The same
letter again goes on to the next row beginning with it. A space counts as a letter while
a word is under way, and otherwise picks the row.

<!--compose-->
A row whose label is drawn with `label { }` and not `+"…"` has no words to be found by.
<!--/compose-->

**Opened with a mouse**, the menu holds the focus without showing it: no row is focused
and no ring is drawn until a key is pressed. The first arrow then goes to the first row
(Up to the last), and a letter to the row it begins, with the ring on it. When a pointer
opens a submenu by resting on its row, the keys stay with the menu the row is in.

<!--compose-->
On touch the menu takes no focus.

The menu does not return focus to the anchor on close. After it is dismissed from the
keyboard, focus is wherever the composition left it. Where the anchor matters, such as
in a toolbar the user was working through, hold a `FocusRequester` on it and request
focus in the `onDismissRequest`.
<!--/compose-->

<!--svelte-->
In Svelte the first arrow goes to the selected row, where there is one. Closing
the menu gives the focus back to what opened it.
<!--/svelte-->

<!--compose-->
`item(selected = true)` reports `Role.RadioButton`, not a checked button, because a sort
order is "one of these". If every row reported "button", a screen reader user could not
tell which one is in force. An unselected item is `Role.Button`.

Items are collected by a builder and not composed as children, so the menu can own the
roles and the keyboard traversal.
<!--/compose-->

<!--svelte-->
In Svelte a row is a `menuitem`. One given `selected`, true or false, is a
`menuitemradio` that says whether it is the one in force, because a sort order is "one
of these". With `multiple` as well it is a `menuitemcheckbox`, for rows that are each on
or off. Give the button that opens the menu `aria-haspopup="menu"` and `aria-expanded`,
and the menu an `aria-label`.
<!--/svelte-->

A divider is the menu's own text colour at a low alpha, not a line token. It stands off
the raised panel by as much as a list's divider stands off a list, in light and dark,
and on a theme's own panel colour.

At [high contrast](../accessibility.md#what-high-actually-changes) the panel's border
and the dividers go to the near-ink `outline`. The border is otherwise the faint
`outlineSubtle`. Both thicken with the tier, as does the focus ring. Where a long menu
shows a scrollbar, it stays at full ink and does not fade when idle.

The action row's cells also take the tier's edge, filled or not, as a ghost button does.

Under reduced motion the menu, and any submenu, fades in where it opens instead of
growing out of its anchor. A submenu opening in place fades in over its row, and the
menu under it dims without drawing back. At every setting, a pressed row shows a tonal
wash and never shrinks.
