<!-- What a command palette draws: its field, and what that has found. New each time it opens, so the highlight starts at the top. -->
<script lang="ts">
	import { tick, untrack } from 'svelte';
	import { fadingEdges } from '../components/list/fading-edges.ts';
	import ListItem from '../components/list/ListItem.svelte';
	import { scrollbar } from '../components/list/scrollbar.ts';
	import Kbd from '../components/display/Kbd.svelte';
	import SearchField from '../components/text/SearchField.svelte';
	import { provideGroup } from '../foundation/group-context.ts';
	import Icon from '../foundation/Icon.svelte';
	import Surface from '../foundation/Surface.svelte';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { lengthValue, styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { commandRuns, commandsFor, type Command } from './command-matching.ts';
	import type { CommandPaletteProps } from './CommandPalette.svelte';
	import { layerInsets, panelShadow } from './dialog-parts.svelte.ts';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import { overlayAppearance } from './overlay-maths.ts';

	type Given = Omit<CommandPaletteProps, 'visible' | 'onDismissRequest'>;
	type Decided = 'query' | 'placeholder' | 'emptyLabel' | 'dismissible' | 'matches' | 'similarity';

	const theme = useTheme();
	const choices = enclosingTheme()!.choices;
	const defaults = $derived({ ...componentDefaults, ...choices.tokens.componentDefaults });

	let {
		commands,
		query = $bindable(),
		placeholder,
		emptyLabel,
		width = defaults.commandPaletteWidth,
		maxHeight = defaults.commandPaletteMaxHeight,
		topInset = defaults.commandPaletteTopInset,
		dismissible,
		matches,
		similarity,
		onDismiss,
		style,
		...rest
	}: Given & Required<Pick<Given, Decided>> & { onDismiss: () => void } = $props();

	const typed = untrack(() => query);
	const uid = $props.id();
	const enclosing = enclosingShown();
	const looks = $derived(overlayAppearance(enclosing?.()?.progress ?? 1, 1.03, theme.reduceMotion));
	let insets = $state.raw({ top: 0, right: 0, bottom: 0, left: 0 });
	provideGroup();

	const found = $derived(commandsFor(commands, query, matches, similarity));
	const runs = $derived(commandRuns(found, !query.trim()));
	// Back to the top at every key: what is typed changes the list, and the top is
	// where the reader is looking.
	let arrowed = $derived.by((): number | undefined => {
		void query;
		return undefined;
	});
	/** The app can take commands away as well, with nothing typed. */
	const highlighted = $derived(Math.min(arrowed ?? 0, found.length - 1));

	const place = $derived.by(() => {
		if (!found.length) return emptyLabel;
		const { itemOfCount, labelledValue } = theme.strings;
		return labelledValue(found[highlighted]!.label, itemOfCount(theme.formats.quantity(highlighted + 1), theme.formats.quantity(found.length)));
	});
	const opened = untrack(() => place);
	// The field says which row an arrow goes to. That the list has changed under the
	// typing, with the field still on its first row, nothing would say.
	const said = $derived(!found.length ? emptyLabel : arrowed !== undefined || (query === typed && place === opened) ? '' : place);

	let list = $state.raw<HTMLElement>();
	$effect(() => {
		void query;
		list?.scrollTo({ top: 0, behavior: 'instant' });
	});
	function arrow(step: number) {
		if (!found.length) return;
		arrowed = (highlighted + step + found.length) % found.length;
		void tick().then(() =>
			document.getElementById(`${uid}-${highlighted}`)?.closest('.k-group-row')?.scrollIntoView({ block: 'nearest', behavior: theme.reduceMotion ? 'instant' : 'smooth' }),
		);
	}

	function run(command: Command | undefined) {
		if (!command || command.disabled) return;
		command.onAction();
		onDismiss();
	}

	function pressed(event: KeyboardEvent) {
		// While an input method is at work, these choose one of its words.
		if (event.isComposing) return;
		if (event.key === 'ArrowDown') arrow(1);
		else if (event.key === 'ArrowUp') arrow(-1);
		else if (event.key === 'Enter') run(found[highlighted]);
		// Kept either way: from the browser, which would empty the field, and from what is under a palette that stays.
		else if (event.key === 'Escape') dismissible && onDismiss();
		else return;
		event.preventDefault();
	}
</script>

<div
	class="frame"
	style:opacity={looks.opacity}
	style:scale={looks.scale === 1 ? undefined : looks.scale}
	style:--_top="{insets.top}px"
	style:--_right="{insets.right}px"
	style:--_bottom="{insets.bottom}px"
	style:--_left="{insets.left}px"
	style:--_down={lengthValue(topInset)}
	{@attach layerInsets((next) => (insets = next))}
>
	<Surface
		role="dialog"
		aria-label={placeholder}
		{...rest}
		shape="panel"
		containerColour="surface"
		contentColour="content"
		style={styles(
			{
				'box-shadow': panelShadow,
				display: 'flex',
				'flex-direction': 'column',
				gap: 'var(--_gap)',
				width: '100%',
				'max-width': lengthValue(width),
				'max-height': '100%',
				padding: 'var(--_gap)',
				overflow: 'clip',
				'pointer-events': 'auto',
			},
			style,
		)}
	>
		<SearchField
			bind:value={query}
			{placeholder}
			searchIcon={null}
			clearIcon={null}
			shape="var(--_inner)"
			autofocus
			role="combobox"
			aria-expanded={found.length > 0}
			aria-controls="{uid}-list"
			aria-autocomplete="list"
			aria-activedescendant={found.length ? `${uid}-${highlighted}` : undefined}
			autocomplete="off"
			autocapitalize="none"
			spellcheck={false}
			enterkeyhint="go"
			onkeydown={pressed}
			style="flex: none; width: 100%"
		/>
		{#if found.length}
			<!-- The keys are the field's, and a press on a row leaves the focus there. -->
			<!-- svelte-ignore a11y_interactive_supports_focus -->
			<div
				bind:this={list}
				id="{uid}-list"
				class="list"
				role="listbox"
				aria-label={placeholder}
				style:max-height={lengthValue(maxHeight)}
				onmousedown={(event) => event.preventDefault()}
				{@attach fadingEdges()}
				{@attach scrollbar()}
			>
				{#each runs as { group, commands } (commands[0]!.command.id)}
					{const heading = $derived(`${uid}-over-${commands[0]!.at}`)}
					<div class="run" role={group ? 'group' : 'none'} aria-labelledby={group && heading}>
						{#if group}<div id={heading} class="heading k-type-label-medium" role="presentation">{group}</div>{/if}
						<div class="rows k-group" role="none">
							{#each commands as { command, at } (command.id)}
								<ListItem
									id="{uid}-{at}"
									role="option"
									tabindex={-1}
									label={command.label}
									leading={command.icon && glyph}
									trailing={command.shortcut ? keys : undefined}
									{...command.shortcut ? { 'aria-description': command.shortcut } : {}}
									selected={at === highlighted}
									disabled={command.disabled}
									shape="var(--_inner)"
									style="flex: none"
									onclick={() => run(command)}
								/>
								{#snippet glyph()}<Icon icon={command.icon!} />{/snippet}
								{#snippet keys()}<Kbd colour={command.disabled ? 'contentDisabled' : 'contentMuted'}>{command.shortcut}</Kbd>{/snippet}
							{/each}
						</div>
					</div>
				{/each}
			</div>
		{:else}
			<div class="none k-type-body-medium" aria-hidden="true">{emptyLabel}</div>
		{/if}
		<span class="said" role="status">{said}</span>
	</Surface>
</div>

<style>
	.frame {
		--_gap: var(--k-spacing-xs);
		/* The panel's corner less the gap, so that the field and the rows run parallel to it. */
		--_inner: max(0px, calc(var(--k-shape-panel) - var(--_gap) * var(--k-corner-scale)));
		position: absolute;
		inset: 0;
		display: flex;
		align-items: flex-start;
		justify-content: center;
		box-sizing: border-box;
		padding: calc(var(--_top) + var(--_down)) calc(var(--k-spacing-md) + var(--_right)) calc(var(--k-spacing-md) + var(--_bottom)) calc(var(--k-spacing-md) + var(--_left));
		transform-origin: center;
	}
	.list {
		display: flex;
		flex: 0 1 auto;
		flex-direction: column;
		min-height: 0;
		overflow-y: auto;
		overscroll-behavior: contain;
		/* A row brought into view stands clear of the fade. */
		scroll-padding-block: 24px;
	}
	.run {
		flex: none;
	}
	.rows {
		display: flex;
		flex-direction: column;
		gap: var(--k-list-item-spacing);
	}
	.run + .run {
		margin-top: calc(var(--k-list-item-spacing) + var(--_gap));
	}
	.heading {
		padding-block: var(--k-spacing-xs);
		padding-inline: var(--k-spacing-md) var(--k-spacing-xs);
		color: var(--k-colour-content-muted);
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
	.run + .run > .heading {
		padding-top: calc(var(--k-spacing-md) - var(--_gap));
	}
	/* The first of a group is brought into view with its name. */
	.heading + .rows > :global(:first-child) {
		scroll-margin-top: calc(var(--k-type-label-medium-size) * var(--k-type-label-medium-line-height) + var(--k-spacing-xs) * 2);
	}
	.none {
		flex: none;
		padding: var(--k-spacing-sm) var(--k-spacing-xs);
		color: var(--k-colour-content-muted);
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
