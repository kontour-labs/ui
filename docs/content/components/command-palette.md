# `CommandPalette`

Every action in the app, by name, from the keyboard.

<!--sample:CommandPaletteBasics-->
```kotlin
var open by remember { mutableStateOf(false) }
val commands = remember {
    listOf(
        Command("plan", "Plan a trip", onAction = { plan() }, shortcut = "P"),
        Command("saved", "Saved trips", onAction = { nearby() }, keywords = listOf("favourites")),
        Command("offline", "Download for offline", onAction = { save() }, enabled = false),
    )
}

CommandPalette(visible = open, onDismissRequest = { open = false }, commands = commands)
```

<!--sample:CommandPaletteBasics-->
```svelte
<script lang="ts">
	import { CommandPalette, type Command } from '@kontour-labs/ui';

	let open = $state(false);
	const commands: Command[] = [
		{ id: 'plan', label: 'Plan a trip', onAction: plan, shortcut: 'P' },
		{ id: 'saved', label: 'Saved trips', onAction: nearby, keywords: ['favourites'] },
		{ id: 'offline', label: 'Download for offline', onAction: save, disabled: true },
	];

	function pressed(event: KeyboardEvent) {
		if (event.key !== 'k' || !(event.metaKey || event.ctrlKey)) return;
		event.preventDefault();
		open = true;
	}
</script>

<svelte:window onkeydown={pressed} />

<CommandPalette bind:visible={open} {commands} />
```

Commands carry `keywords` as well as a label, so "prefs" finds Settings. The `shortcut`
string is shown but not bound: bind the keys where the action is.

<!--svelte-->
In Svelte `visible` can be bound, or go with `onDismissRequest`, as a
[`Dialog`](dialog.md)'s can. A command that can't be run now is `disabled`.
<!--/svelte-->

The palette hangs near the top of the window, so the list grows down as it filters and
the panel does not jump. It keeps clear of the window's insets and, by
the theme's `md` spacing, its sides. On a phone it is the width of the screen less a margin,
and on a wider window it stops at `width`.

**The closest first.** Typing filters the commands with `matches` and orders what is
left by `similarity`, closest first. "set" puts *Set theme* (the label starts with it)
ahead of *Sync settings* (a word in it does), ahead of *Preferences* (its keyword
*settings* does), ahead of *Reset zoom* (the query is inside a word). The highlight is
on the top row, so Enter runs the closest. Commands that answer as closely keep their
order in `commands`, and with nothing typed the list is in that order.

Past `maxHeight` the results scroll. They fade out at whichever end there are more of
them ([`fadingEdges`](modifier-fading-edges.md)), so a row cut off at the panel's foot
does not read as the last.

**It is made for the keyboard.** It opens on a chord, filters as you type, moves with
the arrow keys and runs on Enter, without the pointer being touched. See [the overlay
guide](../overlays.md#the-keyboard-is-the-point).

---

## Accessibility

The field takes focus when the palette opens, so a keyboard user types straight into it.
Up and down move the selection, Enter runs it and Escape closes, with something typed or
not. Focus goes back to where it was.

<!--compose-->
The keys go through `onPreviewKeyEvent`, before the field's own editing handlers.
<!--/compose-->

<!--svelte-->
In Svelte the field is a `combobox` over a `listbox`, and the focus stays in it. The
highlighted command is its `aria-activedescendant`, which is what a screen reader follows
as the arrows move, and typing says the command now on top and how many there are. While a
word is being composed, in Japanese or Chinese, the keys are the keyboard's.
<!--/svelte-->

**A command reachable only from the palette is unreachable on a phone**, where there is
no keyboard shortcut to open it. As with a context menu, use the palette as a faster way
to actions that already exist elsewhere.

At high contrast each result row and the search field take an outline. The highlighted
row takes an accent one as well, as a selected [`ListItem`](list-item.md) does. The panel takes an edge too, as a [`Dialog`](dialog.md)
on the same dimmed layer does.

Under reduced motion the palette fades in where it rests instead of settling from a
slightly larger scale. Arrowing past the last visible row brings the highlight into view
at once instead of scrolling to it.
