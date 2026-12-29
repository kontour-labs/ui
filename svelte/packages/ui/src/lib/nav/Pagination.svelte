<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';

	export interface PaginationProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The page the reader is on, counted from 0. Bind it, or give it and listen to `onValueChange`. */
		value?: number;
		/** How many pages there are. With one or none, nothing is drawn. */
		pageCount: number;
		/** Called with the page a reader goes to, counted from 0. */
		onValueChange?: (page: number) => void;
		/**
		 * Where a page is, which makes every one of them a link: they open in a new
		 * tab and work before JavaScript has loaded. `value` is then whatever the
		 * page that is open says it is.
		 */
		href?: (page: number) => string;
		/** No page can be chosen. */
		disabled?: boolean;
		/** How many pages to show either side of this one. Fewer are shown where they don't fit. */
		window?: number;
		/** The arrow back. The theme's chevron, pointing back by the reading direction, where it is left out. */
		previousIcon?: IconSource;
		/** The glyph of the button on to the next page. */
		nextIcon?: IconSource;
		/** What a screen reader calls the arrow back. `theme.strings.previousPage` where it is left out. */
		previousLabel?: string;
		/** What a screen reader calls that button. "Next page" where it is left out. */
		nextLabel?: string;
		/** Whether a gap opens a field to type a page into. For many pages, where the next numbers are a long way from most. */
		allowJump?: boolean;
		/** What a screen reader calls a gap that opens. `theme.strings.goToPage` where it is left out. */
		jumpLabel?: string;
		/** The button beside the field. `theme.strings.goToPageConfirm` where it is left out. */
		jumpConfirmLabel?: string;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import Button from '../components/action/Button.svelte';
	import IconButton from '../components/action/IconButton.svelte';
	import TextField from '../components/text/TextField.svelte';
	import { clamp } from '../interaction/clamp.ts';
	import { press } from '../interaction/press.ts';
	import Popover from '../overlay/Popover.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { compactSlots, compactWindow, pageButtonSize, paginationSlots, widestWindow, type RowMeasurements } from './pagination.ts';

	let {
		value = $bindable(0),
		pageCount,
		onValueChange,
		href,
		disabled = false,
		window: requested = 1,
		previousIcon,
		nextIcon,
		previousLabel,
		nextLabel,
		allowJump = false,
		jumpLabel,
		jumpConfirmLabel,
		class: className,
		...rest
	}: PaginationProps = $props();

	const theme = useTheme();
	let jumped: HTMLAnchorElement | undefined = $state();
	/** Unknown until the page's script has run, and until then the row goes on to a second line instead. */
	let room = $state.raw<RowMeasurements>();
	let openGap = $state<number>();
	let typed = $state('');

	const fitted = $derived(room ? widestWindow(pageCount, requested, room) : requested);
	const compact = $derived(fitted === compactWindow);
	const slots = $derived(compact ? compactSlots(value, pageCount) : paginationSlots(value, pageCount, fitted));
	const gaps = $derived(slots.filter((slot) => slot.type === 'gap').length);

	const range = $derived(`${theme.formats.integer(1)}–${theme.formats.integer(pageCount)}`);

	const measures: Attachment<HTMLElement> = (nav) => {
		const read = () => {
			const { gap } = getComputedStyle(nav.firstElementChild!);
			const page = nav.querySelector<HTMLElement>('[data-page]');
			room = {
				available: nav.clientWidth,
				gap: parseFloat(gap) || 0,
				button: Math.max(pageButtonSize, page ? parseFloat(getComputedStyle(page).minWidth) : 0),
				arrow: nav.querySelector<HTMLElement>('li')!.offsetWidth,
			};
		};
		const sizes = new ResizeObserver(read);
		sizes.observe(nav);
		read();
		return () => sizes.disconnect();
	};

	function go(page: number) {
		// A link goes there itself, and the page it opens says which one it is.
		if (!href) value = page;
		onValueChange?.(page);
	}
	function follow(event: MouseEvent, page: number) {
		// A new tab leaves this one where it is.
		if (href && (event.ctrlKey || event.metaKey || event.shiftKey || event.altKey)) return;
		go(page);
	}

	function jump(event: SubmitEvent) {
		event.preventDefault();
		// In the reader's digits or in Western ones.
		const page = theme.formats.parseDecimal(typed);
		typed = '';
		openGap = undefined;
		if (page === null || page < 1 || !Number.isInteger(page)) return;
		// Past the end is the end: an error for that would be a lecture.
		const to = clamp(page - 1, 0, pageCount - 1);
		if (href && jumped) {
			// By a link, so that it goes the way that the others do.
			jumped.href = href(to);
			jumped.click();
		} else {
			go(to);
		}
	}
</script>

<!--
@component
Numbered pages through a long result.

```svelte
<Pagination aria-label="Pages of results" value={data.page} pageCount={data.pageCount} href={(page) => `?page=${page + 1}`} />

<Pagination aria-label="Pages of results" bind:value={page} pageCount={40} allowJump />
```

Give it an `href` wherever the page is in the address, which is nearly always
right: a reader can then send it to somebody, and go back. For a list that people
only read down, load more at its end instead.
-->
{#snippet arrow(to: number, icon: IconSource, turns: boolean, label: string, off: boolean)}
	<span class="arrow" data-turns={turns ? '' : undefined}>
		<IconButton {icon} aria-label={label} disabled={disabled || off} href={off ? undefined : href?.(to)} onclick={(event: MouseEvent) => follow(event, to)} />
	</span>
{/snippet}

{#snippet number(index: number)}
	{const label = $derived(theme.strings.pageNumber(theme.formats.quantity(index + 1)))}
	{const shared = $derived({
		class: 'page k-press k-focus-ring k-touch-target k-type-body-medium',
		'aria-label': label,
		'aria-current': index === value ? ('page' as const) : undefined,
	})}
	{#if href}
		<a
			{...shared}
			href={disabled ? undefined : href(index)}
			role={disabled ? 'link' : undefined}
			aria-disabled={disabled || undefined}
			onclick={disabled ? undefined : (event) => follow(event, index)}
			{@attach press}>{theme.formats.integer(index + 1)}</a
		>
	{:else}
		<button {...shared} type="button" {disabled} onclick={() => go(index)} {@attach press}>{theme.formats.integer(index + 1)}</button>
	{/if}
{/snippet}

{#if pageCount > 1}
	<nav {...rest} class={['pagination', className]} data-disabled={disabled ? '' : undefined} data-fits={room ? '' : undefined} data-gaps={gaps || undefined} data-compact={compact ? '' : undefined} {@attach measures}>
		<ol>
			<li>{@render arrow(value - 1, previousIcon ?? theme.icons.chevronLeft, !previousIcon, previousLabel ?? theme.strings.previousPage, value <= 0)}</li>
			{#each slots as slot, index (slot.type === 'page' ? slot.index : `gap ${index < slots.length / 2 ? 'before' : 'after'}`)}
				{#if slot.type === 'page'}
					<li class="slot" data-page>{@render number(slot.index)}</li>
				{:else if allowJump && !disabled}
					<li class="gap">
						<button
							class="jump k-press k-focus-ring k-touch-target k-type-body-medium"
							type="button"
							aria-label={jumpLabel ?? theme.strings.goToPage}
							aria-haspopup="dialog"
							aria-expanded={openGap === index}
							onclick={() => (openGap = openGap === index ? undefined : index)}
							{@attach press}>…</button
						>
						<Popover aria-label={jumpLabel ?? theme.strings.goToPage} visible={openGap === index} onDismissRequest={() => (openGap = undefined)}>
							<form class="to" onsubmit={jump}>
								<TextField
									bind:value={typed}
									aria-label={jumpLabel ?? theme.strings.goToPage}
									placeholder={range}
									inputmode="numeric"
									enterkeyhint="go"
									autocomplete="off"
									style="width: calc({range.length}ch + 2.5rem); min-width: 96px"
								/>
								<Button type="submit" size="small">{jumpConfirmLabel ?? theme.strings.goToPageConfirm}</Button>
							</form>
						</Popover>
					</li>
				{:else}
					<!-- Nothing that a reader could do with hearing it. -->
					<li class="gap k-type-body-medium" aria-hidden="true">…</li>
				{/if}
			{/each}
			<li>{@render arrow(value + 1, nextIcon ?? theme.icons.chevronRight, !nextIcon, nextLabel ?? theme.strings.nextPage, value >= pageCount - 1)}</li>
		</ol>
		{#if href && allowJump}<!-- svelte-ignore a11y_missing_attribute, a11y_consider_explicit_label --><a bind:this={jumped} hidden></a>{/if}
	</nav>
{/if}

<style>
	/*
	 * A gap is wider where that keeps the row as wide on every page, so that an
	 * arrow stays under the finger that is pressing it. Two gaps have the room of
	 * the page that one of them is short of. In a compact row there are as many
	 * pages either way, and one gap has the room of two.
	 */
	.pagination {
		--_gap: 24px;
		max-width: 100%;
	}
	.pagination[data-gaps='2'] {
		--_gap: calc((max(36px, var(--k-sizing-min-touch-target)) + 24px) / 2);
	}
	.pagination[data-compact] {
		--_gap: 24px;
	}
	.pagination[data-compact][data-gaps='1'] {
		--_gap: calc(48px + var(--k-spacing-xxs));
	}
	/* As wide as the row where it can be, and what is left where it can't, which is what it is measured by. */
	:where(.pagination) {
		width: 100%;
	}

	ol {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--k-spacing-xxs);
		margin: 0;
		padding: 0;
		list-style: none;
	}
	.pagination[data-fits] ol {
		flex-wrap: nowrap;
	}
	li {
		flex: none;
	}

	.slot {
		display: grid;
		place-items: center;
		min-width: max(36px, var(--k-sizing-min-touch-target));
	}
	.gap {
		display: grid;
		place-items: center;
		min-width: var(--_gap);
		color: var(--k-colour-content-subtle);
	}
	.pagination[data-disabled] .gap {
		color: var(--k-colour-content-disabled);
	}

	.page,
	.jump {
		--_height: 36px;
		--_press-scale: var(--k-press-scale-small);
		--_border-width: calc(var(--k-high-contrast) * var(--k-sizing-border-width));
		display: grid;
		place-items: center;
		box-sizing: border-box;
		min-width: 36px;
		min-height: 36px;
		margin-inline: 0;
		padding: 0;
		border: var(--_border-width) solid var(--k-colour-outline);
		border-radius: var(--k-shape-control);
		corner-shape: var(--k-corner-shape-capsule);
		background: none;
		color: var(--k-colour-content-muted);
		text-decoration: none;
	}
	/* A finger has the room at its sides that the row keeps for it. */
	.page::before {
		inset-inline: calc((max(36px, var(--k-sizing-min-touch-target)) - 36px) / -2 - var(--_border-width));
	}
	.page[aria-current] {
		border-color: var(--k-colour-accent-solid);
		background-color: var(--k-colour-accent-container);
		color: var(--k-colour-accent-on-container);
	}
	.page:is(:disabled, [aria-disabled='true']) {
		border-color: var(--k-colour-outline);
		color: var(--k-colour-content-disabled);
	}
	.page[aria-current]:is(:disabled, [aria-disabled='true']) {
		background-color: var(--k-colour-surface-sunken);
	}

	.jump {
		--_border-width: 0px;
		--_press-scale: 0.97;
		min-width: var(--_gap);
		border: 0;
		color: inherit;
	}

	.to {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}

	/* Only CSS knows which way the page reads before the script has run. */
	.arrow {
		display: grid;
	}
	.arrow[data-turns] :global(.icon) {
		scale: var(--k-direction, 1) 1;
	}
</style>
