<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../theme/css.ts';
	import type { Command } from './command-matching.ts';

	/** `class`, `style` and the rest go on the panel. */
	export interface CommandPaletteProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone, or has run something. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** Everything it can find and run. */
		commands: readonly Command[];
		/** What is typed. Bind it to read it, or to empty it for the next time. */
		query?: string;
		/** What the field asks for. It is the palette's name to a screen reader too. */
		placeholder?: string;
		/** What it says when nothing matches. */
		emptyLabel?: string;
		/** As wide as it gets. */
		width?: Length;
		/** As tall as the results get before they scroll. */
		maxHeight?: Length;
		/** How far down it is. It is not in the middle, because the list grows and shrinks under the typing, and the field would move at every key. */
		topInset?: Length;
		/** Whether Escape or a press outside closes it. Running a command always does. */
		dismissible?: boolean;
		/** Whether a command answers what is typed. */
		matches?: (command: Command, query: string) => boolean;
		/** How closely it does, higher first. */
		similarity?: (command: Command, query: string) => number;
	}
</script>

<script lang="ts">
	import { useTheme } from '../theme/context.svelte.ts';
	import { commandMatches, commandSimilarity } from './command-matching.ts';
	import CommandPalettePanel from './CommandPalettePanel.svelte';
	import Overlay from './Overlay.svelte';

	const theme = useTheme();

	let {
		visible = $bindable(false),
		onDismissRequest,
		query = $bindable(''),
		placeholder = theme.strings.commandPalettePlaceholder,
		emptyLabel = theme.strings.noMatchingCommands,
		dismissible = true,
		matches = (command, typed) => commandMatches(command, typed, theme.formats),
		similarity = (command, typed) => commandSimilarity(command, typed, theme.formats),
		...rest
	}: CommandPaletteProps = $props();

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
</script>

<!--
@component
Search over things to do: typed at, and run with Enter.

```svelte
<CommandPalette
	bind:visible={open}
	commands={[
		{ id: 'plan', label: 'Plan a trip', onAction: plan, shortcut: '⌘P' },
		{ id: 'saved', label: 'Saved trips', onAction: openSaved, keywords: ['favourites'] },
	]}
/>
```

Up and down move along the list and round its ends, Enter runs what is highlighted,
and Escape closes it. What opens it, ⌘K or a button, is the app's.

With nothing typed, commands next to each other with the same `group` are drawn as one,
under its name. Once something is typed there are no headings: the closest come first,
whichever group they are in.

It runs something and closes, and has no value: for choosing one, there is `Combobox`.
-->
<Overlay {visible} layer="dialog" {dismissible} dismissLabel={theme.strings.dismiss} onDismiss={dismiss}>
	<CommandPalettePanel {...rest} bind:query {placeholder} {emptyLabel} {dismissible} {matches} {similarity} onDismiss={dismiss} />
</Overlay>
