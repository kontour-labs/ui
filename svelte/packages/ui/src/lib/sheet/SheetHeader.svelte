<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { IconSource } from '../icons/icon-data.ts';

	/**
	 * How much room a sheet's header takes, and where its title is.
	 *
	 * - `small`: one line, with the title first.
	 * - `centred`: one line, with the title in the middle of the header, for one with
	 *   a control on both sides. A title too long for that is as it is in `small`.
	 * - `large`: the controls, and under them a large title. For a sheet that is
	 *   somewhere to go, a whole trip or a form, and not a panel over the page.
	 */
	export type SheetHeaderStyle = 'small' | 'centred' | 'large';

	export interface SheetHeaderProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The title. A heading, to a screen reader. */
		label: Slot;
		/** A second line, under the title. */
		supporting?: Slot;
		/** What comes before the title: an `<Icon>` or an `<Avatar>`. */
		leading?: Slot;
		/** How large the title is, and where it sits. */
		headerStyle?: SheetHeaderStyle;
		/** What the close button does. The sheet it is in is closed where this is left out, if it can be. `null` for no button. */
		onClose?: (() => void) | null;
		/** What a screen reader calls the close button. "Close" where it is left out. */
		closeLabel?: string;
		/** The close button's glyph. */
		closeIcon?: IconSource;
		/** Shows a back button first, for a sheet that has gone a step in and comes back without closing. */
		onBack?: () => void;
		/** What a screen reader calls the back button. "Back" where it is left out. */
		backLabel?: string;
		/** The back button's glyph. The theme's, which points the way the reader reads, where it is left out. */
		backIcon?: IconSource;
		/** Something else to lead with, in the back button's place. */
		navigation?: Snippet;
		/** Controls at the end, before the close button. */
		actions?: Snippet;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import IconButton from '../components/action/IconButton.svelte';
	import CentredBar from '../foundation/CentredBar.svelte';
	import SlotContent from '../foundation/SlotContent.svelte';
	import BarNavigation from '../nav/BarNavigation.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { inHeaderRoom } from './header-room.svelte.ts';
	import { isHidden } from './sheet-detent.ts';
	import { enclosingSheet, sheetSurroundings } from './sheet-state.svelte.ts';

	const theme = useTheme();
	const sheet = enclosingSheet();
	const surroundings = sheetSurroundings();

	let {
		label,
		supporting,
		leading,
		headerStyle = 'small',
		onClose,
		closeLabel = theme.strings.close,
		closeIcon = theme.icons.close,
		onBack,
		backLabel = theme.strings.back,
		backIcon,
		navigation,
		actions,
		...rest
	}: SheetHeaderProps = $props();

	const close = $derived(onClose === undefined ? (sheet?.detents.some(isHidden) ? () => void sheet.hide() : undefined) : (onClose ?? undefined));
	const leads = $derived(navigation !== undefined || onBack !== undefined);
	const ends = $derived(actions !== undefined || close !== undefined);

	const start = $derived(`calc(var(${leads ? '--k-spacing-xs' : '--k-spacing-md'}) + var(--k-sheet-corner-start, 0px))`);
	const end = 'calc(var(--k-spacing-xs) + var(--k-sheet-corner-end, 0px))';
	let leadingHeight = $state(0);
	/** How much further down it starts, in a list that starts that much further up for it. */
	let lowered = $state(0);
	const hears = inHeaderRoom((room) => (lowered = room));
	// Only one that can be cut off at the top has to say.
	$effect(() => {
		if (surroundings?.banded && (leads || ends)) return untrack(() => surroundings.reachUp());
	});
</script>

<!--
@component
The top of a sheet: its title, and what can be done from there.

```svelte
<SheetHeader label="Perth Underground" supporting="Platform 2 · Joondalup line">
	{#snippet actions()}<IconButton icon={IconStar} aria-label="Favourite" onclick={favourite} />{/snippet}
</SheetHeader>
```

In a `BottomSheet` or a `ModalBottomSheet` it has a button that closes it. In a
side sheet, or anywhere else, give it an `onClose`.
-->
{#snippet nav()}
	{#if leads}
		<div class="controls"><BarNavigation {onBack} {backLabel} {backIcon} {navigation} /></div>
	{/if}
{/snippet}
{#snippet first()}
	{#if leading}<div class="leading" bind:offsetHeight={leadingHeight}><SlotContent content={leading} /></div>{/if}
{/snippet}
{#snippet before()}
	<div class="before">{@render nav()}{@render first()}</div>
{/snippet}
{#snippet after()}
	<div class="controls">
		{@render actions?.()}
		{#if close}<IconButton icon={closeIcon} aria-label={closeLabel} onclick={() => close()} />{/if}
	</div>
{/snippet}
{#snippet title()}
	<div class={['heading', headerStyle === 'large' ? 'k-type-title-large' : 'k-type-title-medium']} role="heading" aria-level="2"><SlotContent content={label} /></div>
	{#if supporting}<div class="supporting k-type-body-small"><SlotContent content={supporting} /></div>{/if}
{/snippet}

<div {...rest} class={['header', rest.class]} data-k-sheet-header data-banded={surroundings?.banded ? '' : undefined} style:--_lowered={lowered ? `${lowered}px` : undefined} {@attach hears}>
	{#if headerStyle === 'large'}
		<div class="large" style:padding-inline="{start} {end}">
			<div class="row" data-controls={leads || ends ? '' : undefined} style:--_leading="{leadingHeight}px">
				{@render nav()}{@render first()}
				{#if ends}<div class="end">{@render after()}</div>{/if}
			</div>
			<div class="title" data-leads={leads ? '' : undefined}>{@render title()}</div>
		</div>
	{:else}
		<CentredBar
			centred={headerStyle === 'centred'}
			startInset={start}
			endInset={end}
			gap="calc(var(--k-spacing-xxs) + var(--k-high-contrast) * (var(--k-spacing-sm) - var(--k-spacing-xxs)))"
			leading={leads || leading ? before : undefined}
			{title}
			trailing={ends ? after : undefined}
		/>
	{/if}
</div>

<style>
	/*
	 * The sheet's inset, measured to what is drawn: the room a button keeps round
	 * its glyph is part of it, and not more of it. Above, a handle's band is all
	 * there is, or as much as one that floats over the content reaches down.
	 */
	.header {
		box-sizing: border-box;
		flex: none;
		width: 100%;
		padding-top: var(--k-sheet-reach, calc(var(--k-spacing-md) + max(var(--k-sheet-corner-start, 0px), var(--k-sheet-corner-end, 0px))));
		padding-bottom: var(--k-spacing-md);
	}
	.header[data-banded] {
		padding-top: calc(var(--k-sheet-reach, 0px) + var(--_lowered, 0px));
	}

	/* As tall as a glyph, whatever is in it: the rest of a button goes over what is above and below. */
	.controls {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		height: var(--k-sizing-icon-large);
	}
	.controls > :global(*) {
		flex: none;
	}
	.before {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.leading {
		--k-icon-size: var(--k-sizing-icon-large);
		display: flex;
		flex: none;
	}

	.heading {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
	.supporting {
		overflow: hidden;
		color: var(--k-colour-content-muted);
		text-box: var(--k-text-box, trim-both text);
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.row {
		--_control: max(var(--k-sizing-control-height-medium), var(--k-sizing-min-touch-target));
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		padding-bottom: var(--k-spacing-xs);
	}
	/* The title is under the buttons themselves, and not only their glyphs. */
	.row[data-controls] {
		padding-bottom: calc(var(--k-spacing-xs) + (max(var(--_control), var(--_leading)) - max(var(--k-sizing-icon-large), var(--_leading))) / 2);
	}
	.end {
		margin-inline-start: auto;
	}
	.title {
		min-width: 0;
	}
	/* In line with what it heads, whatever is above it. */
	.title[data-leads] {
		padding-inline-start: calc(var(--k-spacing-md) - var(--k-spacing-xs));
	}
</style>
