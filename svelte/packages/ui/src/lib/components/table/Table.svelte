<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Length } from '../../theme/css.ts';
	import type { TableColours, TableColumn, TableLines, TableSelection, TableSort } from './table.ts';

	export interface TableProps<T, K = T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The rows, in the order they are shown. */
		items: readonly T[];
		/** What each row shows, a column at a time. */
		columns: readonly TableColumn<T>[];
		/** What the table is of. A screen reader says it on the way in. */
		'aria-label'?: string;
		/** Whether nothing in it answers a press. It still scrolls. */
		disabled?: boolean;
		/** What tells one row from the rest, for `selected` and for a list that changes. The row itself, where it is left out. */
		key?: (item: T) => K;
		/** The element that scrolls, to bind. It has its own `scrollTop`, `scrollLeft` and `scrollTo`. */
		scroller?: HTMLElement;
		/** How many of the first columns stay put as the rest scroll across: as many of them as fit in half of the view. */
		stickyColumns?: number;
		/** Whether those get narrower as the rest scroll past, cut and not wrapped, which leaves a phone more room. */
		narrowStickyColumns?: boolean;
		/** Whether every second row has a ground of its own. */
		striped?: boolean;
		/** The rules between things: none, one under each row, or one between the columns as well. */
		lines?: TableLines;
		/** Whether it has a line round it, and round corners. */
		outlined?: boolean;
		/** What the rows are sorted by, which a column's head then says. Sorting them is yours. */
		sort?: TableSort | null;
		/** Hears a press on a column's head, with what it asks for. Without it no head can be pressed. */
		onSortChange?: (sort: TableSort) => void;
		/** The theme's, where it is left out. */
		sortAscendingIcon?: IconSource;
		/** The theme's, where it is left out. */
		sortDescendingIcon?: IconSource;
		/** Whether rows can be picked, and how many at once. */
		selection?: TableSelection;
		/** The keys of the rows that are picked. Bind it, or hear `onSelectedChange`. */
		selected?: ReadonlySet<K>;
		/** Called with the keys of every row that is now picked. */
		onSelectedChange?: (selected: Set<K>) => void;
		/** Opens a row. With `selection="multiple"` as well, the checkbox picks it. */
		onRowClick?: (item: T) => void;
		/** Where a row goes, which makes it a link. */
		rowHref?: (item: T) => string;
		/** What a screen reader calls a row, in place of the words in its cells. */
		rowAnnouncement?: (item: T) => string;
		/** The table's colours. Any left out is the theme's. */
		colours?: Partial<TableColours>;
		/** The least a row can be. The theme's `controlHeightMedium`, where it is left out. */
		rowMinHeight?: Length;
	}
</script>

<script lang="ts" generics="T, K = T">
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import type { Slot } from '../../foundation/slot.ts';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Text from '../../foundation/Text.svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import Checkbox from '../selection/Checkbox.svelte';
	import TriStateCheckbox from '../selection/TriStateCheckbox.svelte';
	import { columnKey, fitOf, givenEnds, pinning, sortedBy, tableTracks } from './table.ts';
	import { scrollbar } from '../list/scrollbar.ts';

	const uid = $props.id();

	let {
		items,
		columns,
		'aria-label': label,
		disabled = false,
		key,
		scroller = $bindable(),
		stickyColumns = 0,
		narrowStickyColumns = false,
		striped = false,
		lines = 'rows',
		outlined = false,
		sort = null,
		onSortChange,
		sortAscendingIcon,
		sortDescendingIcon,
		selection = 'none',
		selected = $bindable(new Set<K>()),
		onSelectedChange,
		onRowClick,
		rowHref,
		rowAnnouncement,
		colours,
		rowMinHeight,
		class: className,
		style,
		...rest
	}: TableProps<T, K> = $props();

	const theme = useTheme();
	const feedback = useFeedback();

	const keyOf = (item: T) => (key ? key(item) : item) as K;
	const leading = $derived(selection === 'multiple');
	const tracks = $derived(tableTracks(columns, leading));
	/** What is pinned if there is room, the checkboxes among them. */
	const asked = $derived(Math.min(Math.max(0, stickyColumns) + (leading ? 1 : 0), columns.length + (leading ? 1 : 0)));
	const footed = $derived(columns.some((column) => column.footer !== undefined));

	/** Whether a row has a button, or a link, over the whole of it. The checkbox is the row's own otherwise. */
	const opens = $derived(selection === 'single' || onRowClick !== undefined || rowHref !== undefined);
	const ticks = $derived(leading && !opens);
	/** Which cell that is in: one that doesn't stay put, or it would only be as large as the cell. */
	const opener = $derived(Math.min(Math.max(0, stickyColumns), columns.length - 1));

	// Picking.

	function choose(next: Set<K>) {
		selected = next;
		onSelectedChange?.(next);
	}
	function toggle(at: K, on: boolean) {
		const next = new Set(selected);
		if (on) next.add(at);
		else next.delete(at);
		choose(next);
	}
	function open(item: T) {
		if (disabled) return;
		if (selection === 'single') {
			const at = keyOf(item);
			if (!selected.has(at)) feedback.tap();
			choose(new Set([at]));
		}
		onRowClick?.(item);
	}
	const every = $derived.by(() => {
		if (!leading) return 'off';
		const on = items.filter((item) => selected.has(keyOf(item))).length;
		return on === 0 ? 'off' : on === items.length ? 'on' : 'indeterminate';
	});
	/** From some of them it picks the rest, and from all of them lets these go. */
	function chooseEvery() {
		const next = new Set(selected);
		for (const item of items) {
			if (every === 'on') next.delete(keyOf(item));
			else next.add(keyOf(item));
		}
		choose(next);
	}

	/** A press anywhere on a row whose checkbox, or whose button, isn't under it. */
	function onrowclick(event: MouseEvent & { currentTarget: HTMLElement }) {
		if (event.defaultPrevented || (event.target as Element).closest('a, button, input, select, textarea, label, summary, [role="button"]')) return;
		event.currentTarget.querySelector<HTMLElement>(ticks ? '.pick input' : '.open')?.click();
	}

	// Where the pinned columns go. A width that was given is known on the server.
	// One that is worked out from what is in it has to be measured, and until then
	// a column after it scrolls with the rest.

	interface Measured {
		widths: number[];
		viewport: number;
		scroll: number;
		head: number;
		foot: number;
	}
	let measured = $state.raw<Measured>();
	let shift = $state(0);
	let scrolls = $state(false);

	const known = $derived(measured?.widths.length === asked ? measured : undefined);
	const pinned = $derived(known && pinning(known.widths, known.viewport, known.scroll, narrowStickyColumns, leading ? 1 : 0));
	const narrowed = $derived(pinned && pinned.range > 0 && pinned.cuts.some((cut) => cut > 0) ? clamp(shift / pinned.range) : 0);
	const places = $derived.by(() => {
		const given = givenEnds(columns, leading, asked);
		const before = (values: readonly number[], index: number) => values.slice(0, index).reduce((a, b) => a + b, 0);
		return Array.from({ length: asked }, (_, index) => ({
			at: known ? `${before(known.widths, index)}px` : index === 0 ? '0px' : (given[index - 1] ?? '-99999px'),
			end: known ? `${before(known.widths, index + 1)}px` : (given[index] ?? '0px'),
			back: pinned ? before(pinned.cuts, index) : 0,
			cut: pinned?.cuts[index] ?? 0,
		}));
	});
	const pinnedWidth = $derived(known && pinned ? known.widths.slice(0, pinned.count).reduce((a, b) => a + b, 0) : 0);

	const measures: Attachment<HTMLElement> = (root) => {
		const count = asked;
		const cells = [...root.querySelectorAll<HTMLElement>('thead > tr > *')].slice(0, count);
		const [head, foot, table] = [root.querySelector('thead')!, root.querySelector('tfoot'), root.querySelector('table')!];
		const measure = () => {
			const scroll = root.scrollWidth - root.clientWidth;
			scrolls = scroll > 1 || root.scrollHeight - root.clientHeight > 1;
			measured = {
				widths: cells.map((cell) => cell.getBoundingClientRect().width),
				viewport: root.clientWidth,
				scroll: scroll > 1 ? scroll : 0,
				head: head.offsetHeight,
				foot: foot?.offsetHeight ?? 0,
			};
			read();
		};
		// Right to left, a scroller counts down from 0. A bounce past the start is still the start.
		const read = () => (shift = Math.max(0, root.scrollLeft * (getComputedStyle(root).direction === 'rtl' ? -1 : 1)));
		const watching = new ResizeObserver(measure);
		for (const element of [root, table, head, foot, ...cells]) if (element) watching.observe(element);
		root.addEventListener('scroll', read, { passive: true });
		return () => {
			watching.disconnect();
			root.removeEventListener('scroll', read);
		};
	};

	/** What a cell in the column has said of it inline. `index` counts the checkboxes. */
	function placed(index: number, place: string, column?: TableColumn<T>): string {
		return styles({
			'grid-column': place,
			...(index < asked && { '--_at': `var(--_at-${index})`, '--_end': `var(--_end-${index})`, '--_back': `var(--_back-${index})`, '--_cut': `var(--_cut-${index})` }),
			'--_least': column && fitOf(column) !== 'own' ? lengthValue(column.minWidth) : undefined,
			'--_most': column && fitOf(column) === 'contents' ? lengthValue(column.maxWidth) : undefined,
		})!;
	}
	const cells = $derived(
		columns.map((column, at) => {
			const index = leading ? at + 1 : at;
			return {
				column,
				key: columnKey(column),
				numeric: column.numeric === true,
				style: placed(index, tracks.places[at]!, column),
				pin: index < asked ? '' : undefined,
				edge: pinned && index === pinned.count - 1 ? '' : undefined,
				align: column.align ?? (column.numeric ? 'end' : 'start'),
				fit: fitOf(column),
				sorts: onSortChange !== undefined && column.sortable !== false,
			};
		}),
	);
	const lead = $derived({ style: placed(0, '1'), edge: pinned?.count === 1 ? '' : undefined });
</script>

<!--
@component
Rows and columns: a departure board, a list of services, anything a reader looks
down and compares.

```svelte
<script lang="ts">
	let sort = $state<TableSort | null>(null);
	const rows = $derived(sorted(services, sort));
</script>

<Table
	aria-label="Departures"
	items={rows}
	columns={[
		{ title: 'Route', width: 72, text: (it) => it.route },
		{ title: 'Destination', weight: 1, text: (it) => it.destination },
		{ title: 'Departs', numeric: true, text: (it) => it.time },
	]}
	stickyColumns={1}
	{sort}
	onSortChange={(next) => (sort = next)}
	onRowClick={open}
	style="height: 320px"
/>
```

A column is as wide as its `width`, or takes a share of the room by its `weight`,
or is as wide as the widest thing in it. Nothing is squeezed: columns that want
more room than there is scroll across, with the first `stickyColumns` kept in view.

Given a height, the rows scroll between a header and a footer that stay. Without
one it is as tall as its rows, and scrolls with the page.

**Sorting is yours.** A press on a column's head says what was asked for, and the
rows are shown in the order they are given.

For a cell that is more than words, `cell` takes a snippet:

```svelte
{#snippet status(service: Service)}<Badge>{service.status}</Badge>{/snippet}
```

The rows pass under what stays put, which so has a ground: the one of the surface
the table is on, or `colours.container` if you gave one. On a picture, give one.
-->
{#snippet words(content: Slot, most: number)}
	{#if typeof content === 'string'}
		<Text maxLines={most} overflow="ellipsis"><SlotContent {content} /></Text>
	{:else}
		<SlotContent {content} />
	{/if}
{/snippet}

<div
	class={['frame', className]}
	style={styles(
		{
			'--_container': colourValue(colours?.container),
			'--_header': colourValue(colours?.header),
			'--_header-content': colourValue(colours?.headerContent),
			'--_content': colourValue(colours?.content),
			'--_stripe': colourValue(colours?.stripe),
			'--_selected': colourValue(colours?.selectedContainer),
			'--_selected-content': colourValue(colours?.selectedContent),
			'--_lines': colourValue(colours?.lines),
			'--_header-line': colourValue(colours?.headerLine),
			'--_row-height': lengthValue(rowMinHeight),
			'--_head': known && `${known.head}px`,
			'--_foot': known && `${known.foot}px`,
			'--_pinned': known && `${pinnedWidth}px`,
		},
		style,
	)}
>
	<!-- svelte-ignore a11y_no_noninteractive_tabindex (one that scrolls and has nothing in it to focus could not be scrolled from the keyboard) -->
	<div
		{...rest}
		bind:this={scroller}
		class="table"
		data-outlined={outlined ? '' : undefined}
		role={scrolls && label ? 'group' : undefined}
		aria-label={scrolls ? label : undefined}
		tabindex={scrolls && !opens && !leading && !cells.some((cell) => cell.sorts) ? 0 : undefined}
		{@attach measures}
		{@attach scrollbar({ cornerInset: outlined ? 'container' : undefined, contentPadding: { top: 'var(--_head, 0px)', bottom: 'var(--_foot, 0px)' } })}
		{@attach scrollbar({ orientation: 'horizontal', cornerInset: outlined ? 'container' : undefined, contentPadding: { bottom: 'var(--_foot, 0px)', start: 'var(--_pinned, 0px)' } })}
	>
		<!-- The roles are what these have already, and what some browsers take from a table that is laid out as a grid. -->
		<!-- svelte-ignore a11y_no_redundant_roles -->
		<table
			role="table"
			aria-label={label}
			data-lines={lines}
			data-disabled={disabled ? '' : undefined}
			data-shifted={shift > 0 ? '' : undefined}
			data-narrowed={narrowed > 0 ? '' : undefined}
			style={styles({
				'--_tracks': tracks.template,
				...Object.fromEntries(
					places.flatMap(({ at, end, back, cut }, index) => [
						[`--_at-${index}`, at],
						[`--_end-${index}`, end],
						[`--_back-${index}`, `${back}px`],
						[`--_cut-${index}`, `${cut}px`],
					]),
				),
				'--_narrowed': narrowed || undefined,
			})}
		>
			<!-- svelte-ignore a11y_no_redundant_roles -->
			<thead role="rowgroup">
				<!-- svelte-ignore a11y_no_redundant_roles -->
				<tr role="row">
					{#if leading}
						<!-- svelte-ignore a11y_no_redundant_roles -->
						<td role="cell" class="pick" data-pin="" data-edge={lead.edge} style={lead.style}>
							<TriStateCheckbox state={every} disabled={disabled || items.length === 0} aria-label={theme.strings.selectAllRows} onclick={chooseEvery} />
						</td>
					{/if}
					{#each cells as cell (cell.key)}
						{const sorted = $derived(sort?.column === cell.key ? (sort.direction ?? 'ascending') : undefined)}
						<!-- svelte-ignore a11y_no_redundant_roles -->
						<th
							role="columnheader"
							scope="col"
							aria-sort={sorted ?? (cell.sorts ? 'none' : undefined)}
							data-title={cell.fit === 'share' ? cell.column.title : undefined}
							data-pin={cell.pin}
							data-edge={cell.edge}
							data-align={cell.align}
							data-fit={cell.fit}
							data-sorts={cell.sorts ? '' : undefined}
							data-sorted={sorted}
							style={cell.style}
						>
							{#snippet arrow()}
								<span class="arrow">
									{#if sorted}
										<Icon icon={sorted === 'ascending' ? (sortAscendingIcon ?? theme.icons.sortAscending) : (sortDescendingIcon ?? theme.icons.sortDescending)} size="var(--k-sizing-icon-small)" />
									{/if}
								</span>
							{/snippet}
							{#snippet title()}
								<!-- Before the title in a column set against its end, so that the title ends where the figures do. -->
								<span class="title">
									{#if cell.sorts && cell.align === 'end'}{@render arrow()}{/if}
									<Text textStyle="labelMedium" maxLines={2} overflow="ellipsis">{cell.column.title}</Text>
									{#if cell.sorts && cell.align !== 'end'}{@render arrow()}{/if}
								</span>
							{/snippet}
							{#if cell.sorts}
								<button type="button" class="inner sort k-press" {disabled} onclick={() => onSortChange?.(sortedBy(sort, cell.key))} {@attach press}>{@render title()}</button>
							{:else}
								<div class="inner">{@render title()}</div>
							{/if}
						</th>
					{/each}
				</tr>
			</thead>
			<!-- svelte-ignore a11y_no_redundant_roles -->
			<tbody role="rowgroup" class="k-type-body-medium">
				{#each items as item, index (keyOf(item))}
					{const at = $derived(keyOf(item))}
					{const on = $derived(selection !== 'none' && selected.has(at))}
					{const announcement = $derived(rowAnnouncement?.(item))}
					<!-- svelte-ignore a11y_no_redundant_roles, a11y_click_events_have_key_events, a11y_no_noninteractive_element_interactions (the row's checkbox or button has the keyboard, and this only makes it larger) -->
					<tr
						role="row"
						id="{uid}-{index}"
						aria-label={announcement}
						data-striped={striped && index % 2 === 1 ? '' : undefined}
						data-selected={on ? '' : undefined}
						data-acts={(opens || ticks) && !disabled ? '' : undefined}
						data-k-selection-row={ticks ? '' : undefined}
						onclick={opens || ticks ? onrowclick : undefined}
						{@attach ticks && !disabled && press}
					>
						{#if leading}
							<!-- svelte-ignore a11y_no_redundant_roles -->
							<td role="cell" class="pick" data-pin="" data-edge={lead.edge} style={lead.style}>
								<Checkbox
									checked={on}
									{disabled}
									onCheckedChange={(now) => toggle(at, now)}
									aria-label={announcement ?? (opens ? theme.strings.selectRow : undefined)}
									aria-labelledby={ticks && announcement === undefined ? `${uid}-${index}` : undefined}
								/>
							</td>
						{/if}
						{#each cells as cell, column (cell.key)}
							<!-- The first column is what a row is known by, and a screen reader says it on the way down any other. -->
							<svelte:element
								this={column === 0 ? 'th' : 'td'}
								role={column === 0 ? 'rowheader' : 'cell'}
								scope={column === 0 ? 'row' : undefined}
								data-pin={cell.pin}
								data-edge={cell.edge}
								data-align={cell.align}
								data-numeric={cell.numeric ? '' : undefined}
								data-fit={cell.fit}
								style={cell.style}
							>
								<div class="inner">
									{#if cell.column.cell}{@render cell.column.cell(item)}{:else}{@render words(String(cell.column.text?.(item) ?? ''), cell.column.maxLines ?? 1)}{/if}
								</div>
								{#if opens && column === opener}
									{const named = $derived({ 'aria-label': announcement, 'aria-labelledby': announcement === undefined ? `${uid}-${index}` : undefined })}
									{#if rowHref}
										<a class="open" href={disabled ? undefined : rowHref(item)} aria-disabled={disabled ? 'true' : undefined} role={disabled ? 'link' : undefined} {...named} onclick={() => open(item)} {@attach press}></a>
									{:else}
										<button type="button" class="open" {disabled} aria-pressed={selection === 'single' ? on : undefined} {...named} onclick={() => open(item)} {@attach press}></button>
									{/if}
								{/if}
							</svelte:element>
						{/each}
					</tr>
				{/each}
			</tbody>
			{#if footed}
				<!-- svelte-ignore a11y_no_redundant_roles -->
				<tfoot role="rowgroup" class="k-type-body-medium">
					<!-- svelte-ignore a11y_no_redundant_roles -->
					<tr role="row">
						{#if leading}
							<!-- svelte-ignore a11y_no_redundant_roles -->
							<td role="cell" class="pick" data-pin="" data-edge={lead.edge} style={lead.style}></td>
						{/if}
						{#each cells as cell (cell.key)}
							<!-- svelte-ignore a11y_no_redundant_roles -->
							<td role="cell" data-pin={cell.pin} data-edge={cell.edge} data-align={cell.align} data-numeric={cell.numeric ? '' : undefined} data-fit={cell.fit} style={cell.style}>
								<div class="inner">{#if cell.column.footer !== undefined}{@render words(cell.column.footer, 1)}{/if}</div>
							</td>
						{/each}
					</tr>
				</tfoot>
			{/if}
		</table>
	</div>
</div>

<style>
	/* What the bars are laid out in, which stay where they are as the rows go by. */
	:where(.frame) {
		/* What it isn't told is its own to say, and not what it is in. */
		--_container: initial;
		--_content: initial;
		--_selected-content: initial;
		--_head: initial;
		--_foot: initial;
		position: relative;
		isolation: isolate;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		width: 100%;
		min-width: 0;
	}
	:where(.table) {
		flex: 1 1 auto;
		--_rule: var(--k-sizing-divider-thickness);
		--_line: var(--_lines, var(--k-colour-outline-subtle));
		/* What the rows pass under has to cover them. */
		--_ground: var(--k-ground, var(--k-colour-background));
		container-type: inline-size;
		isolation: isolate;
		box-sizing: border-box;
		width: 100%;
		min-width: 0;
		overflow: auto;
		overscroll-behavior-x: contain;
		background-color: var(--_container, transparent);
		scroll-padding-block: var(--_head, var(--k-sizing-control-height-medium)) var(--_foot, 0px);
		scroll-padding-inline-start: var(--_pinned, 0px);
	}
	/*
	 * What is in a part that stays put is in view already, and would be scrolled to
	 * as if it were behind that part. A `scroll-margin` on it would say so, but
	 * Safari has none of it when it is focus that scrolls.
	 */
	:where(.table):has(thead :global(:focus)) {
		scroll-padding-block: 0;
	}
	:where(.table):has([data-pin] :global(:focus)) {
		scroll-padding-inline: 0;
	}
	/* A border and not an outline, which the header and the footer would be drawn over. */
	:where(.table[data-outlined]) {
		border: var(--k-sizing-border-width) solid var(--_line);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
	}
	:where(.table:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
	}

	/*
	 * One grid, whose columns every row has, so that they are worked out from all
	 * that is in them by the browser alone and are right in the server's page.
	 */
	table {
		display: grid;
		grid-template-columns: var(--_tracks);
		align-content: start;
		box-sizing: border-box;
		width: max-content;
		min-width: 100%;
		border-spacing: 0;
		color: var(--_content, var(--k-colour-content));
		text-align: start;
	}
	thead,
	tbody,
	tfoot,
	tr {
		display: grid;
		grid-column: 1 / -1;
		grid-template-columns: subgrid;
	}
	tr {
		position: relative;
		grid-template-rows: minmax(var(--_row-height, var(--k-sizing-control-height-medium)), auto);
	}
	th,
	td {
		--_paint: transparent;
		box-sizing: border-box;
		display: grid;
		grid-row: 1;
		grid-template-columns: minmax(0, 1fr);
		min-width: var(--_least, 48px);
		max-width: var(--_most);
		padding: 0;
		font: inherit;
		text-align: inherit;
	}
	[data-fit='own'],
	.pick {
		min-width: 0;
	}
	/* A share of the room is that whatever is in it. Only its title can ask for more. */
	:is(tbody, tfoot) :is([data-fit='share'], [data-fit='capped']) {
		contain: inline-size;
		min-width: 0;
	}
	thead [data-fit='share'] {
		grid-template-columns: subgrid;
	}
	/* The title again, unseen, in the track that is as wide as it. */
	thead [data-fit='share']::before {
		content: attr(data-title) / '';
		box-sizing: border-box;
		grid-area: 1 / 1;
		height: 0;
		min-width: var(--_least, 48px);
		padding-inline: calc(var(--k-spacing-sm) + var(--_arrow, 0px)) var(--k-spacing-sm);
		overflow: hidden;
		visibility: hidden;
		font: var(--k-type-label-medium-weight) var(--k-type-label-medium-size) / var(--k-type-label-medium-line-height) var(--k-type-label-medium-family);
		letter-spacing: var(--k-type-label-medium-tracking);
		font-feature-settings: var(--k-type-label-medium-features);
		white-space: nowrap;
	}
	thead [data-fit='share'][data-sorts] {
		--_arrow: calc(var(--k-sizing-icon-small) + var(--k-spacing-xxs));
	}
	thead [data-fit='share'] > .inner {
		grid-area: 1 / 1 / 2 / -1;
		contain: inline-size;
	}
	.pick {
		place-items: center;
	}

	.inner {
		box-sizing: border-box;
		display: flex;
		align-items: center;
		min-width: 0;
		padding: var(--k-spacing-xs) var(--k-spacing-sm);
		--k-icon-size: var(--k-sizing-icon-small);
	}
	[data-align='centre'] > .inner {
		justify-content: center;
		text-align: center;
	}
	[data-align='end'] > .inner {
		justify-content: end;
		text-align: end;
	}
	[data-numeric] {
		font-variant-numeric: tabular-nums;
	}
	tfoot {
		font-weight: 600;
	}
	.title {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		min-width: 0;
	}
	/* In a narrow column the title has the room first, and the arrow goes over the padding, whole. */
	.arrow {
		display: flex;
		flex: 0 9999 auto;
		width: var(--k-sizing-icon-small);
		min-width: 0;
		height: var(--k-sizing-icon-small);
	}
	[data-align='end'] .arrow {
		justify-content: end;
	}

	thead {
		color: var(--_header-content, var(--k-colour-content-muted));
	}
	thead [data-sorted] {
		color: var(--_content, var(--k-colour-content));
	}
	table[data-disabled] :is(thead, thead [data-sorted], tbody, tbody tr, tfoot) {
		color: var(--k-colour-content-disabled);
	}

	.sort {
		--_press-scale: 1;
		width: 100%;
		border: 0;
		background: none;
		color: inherit;
		font: inherit;
		text-align: start;
	}
	:is(.sort):focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	/* What stays put as the rows go past, and is over them. */
	thead,
	tfoot {
		position: sticky;
		z-index: 3;
		background: linear-gradient(var(--_header, transparent) 0 0), linear-gradient(var(--_container, transparent) 0 0), var(--_ground);
	}
	thead {
		top: 0;
	}
	tfoot {
		bottom: 0;
	}
	:is(thead, tfoot) [data-pin] {
		--_paint: var(--_header, transparent);
	}
	[data-pin] {
		position: sticky;
		/* From the edge, unless that would leave the columns that stay over half of the view. Then it is let go. */
		inset-inline-start: min(var(--_at) - var(--_back) * var(--_narrowed, 0), (50cqi - var(--_end)) * 1000);
		z-index: 1;
		background: linear-gradient(var(--_paint) 0 0), linear-gradient(var(--_container, transparent) 0 0), var(--_ground);
	}

	tbody tr[data-striped] {
		--_paint-row: var(--_stripe, var(--k-colour-surface-sunken));
	}
	tbody tr[data-selected] {
		--_paint-row: var(--_selected, var(--k-colour-accent-container));
		color: var(--_selected-content, var(--k-colour-accent-on-container));
	}
	tbody tr {
		background-color: var(--_paint-row, transparent);
	}
	tbody [data-pin] {
		--_paint: var(--_paint-row, transparent);
	}

	/*
	 * Over the whole of a row, the columns that stay put as well: the rule under it,
	 * the wash of a press, and at high contrast the line round one that is picked.
	 */
	tr::after {
		content: '';
		position: absolute;
		inset: 0;
		z-index: 2;
		pointer-events: none;
		box-shadow: inset 0 calc(var(--_rule) * -1) var(--_under, transparent);
		transition: background-color var(--k-motion-tween-fast);
	}
	thead tr {
		--_under: var(--_header-line, var(--k-colour-outline));
	}
	tfoot tr::after {
		box-shadow: inset 0 var(--_rule) var(--_header-line, var(--k-colour-outline));
	}
	table:not([data-lines='none']) > tbody > tr:not(:last-child) {
		--_under: var(--_line);
	}
	tbody tr[data-selected]::after {
		box-shadow:
			inset 0 0 0 calc(var(--k-high-contrast) * var(--k-sizing-border-width)) var(--k-colour-accent-solid),
			inset 0 calc(var(--_rule) * -1) var(--_under, transparent);
	}

	/* Between the columns, inside the one before. */
	:is(th, td)::after {
		content: none;
		position: absolute;
		inset-block: 0;
		inset-inline-end: calc(var(--_cut, 0px) * var(--_narrowed, 0));
		width: var(--_rule);
		background-color: var(--_line);
		pointer-events: none;
	}
	table[data-lines='grid'] :is(th, td):not([data-pin], :last-child) {
		background: linear-gradient(var(--_line) 0 0) calc(50% + 50% * var(--k-direction, 1)) 0 / var(--_rule) 100% no-repeat;
	}
	table[data-lines='grid'] [data-pin]:not(:last-child)::after,
	table[data-shifted] [data-edge]::after {
		content: '';
	}

	/* Cut where it now ends, and faded out up to there, so that nothing in it moves. */
	table[data-narrowed] [data-pin] {
		--_gone: calc(var(--_cut) * var(--_narrowed));
		clip-path: inset(0 calc(var(--_gone) * (1 + var(--k-direction, 1)) / 2) 0 calc(var(--_gone) * (1 - var(--k-direction, 1)) / 2));
	}
	table[data-narrowed] [data-pin]:not(.pick) > .inner {
		mask-image: linear-gradient(calc(90deg * var(--k-direction, 1)), black calc(100% - var(--_gone) - 16px), transparent calc(100% - var(--_gone)));
	}

	/* The row's own button, over all of it, and under whatever else in it can be pressed. */
	.open {
		position: absolute;
		inset: 0;
		z-index: 0;
		padding: 0;
		border: 0;
		outline: none;
		background: none;
		-webkit-tap-highlight-color: transparent;
		touch-action: manipulation;
	}
	tr[data-acts],
	tr[data-acts] .open {
		cursor: pointer;
	}
	tr[data-acts] {
		user-select: none;
		-webkit-user-select: none;
	}
	/* What stays put is over the button, and lets a press through to it. */
	tr:has(> * > .open) > [data-pin] {
		pointer-events: none;
	}
	tbody .inner :global(:is(a, button, input, select, textarea, label, summary, [tabindex])),
	tbody .inner :global(:has(> input)),
	tbody .pick > :global(*) {
		position: relative;
		z-index: 1;
		pointer-events: auto;
	}
	tbody .inner :global(:has(> input) > input) {
		position: absolute;
	}

	@media (hover: hover) {
		tr[data-acts]:hover::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	tr[data-acts]:is(:has(> * > .open:is(:active, :global([data-k-pressed]))), [data-k-selection-row]:is(:active, :global([data-k-pressed]), :has(> .pick :global(input[data-k-pressed]))))::after {
		background-color: var(--k-colour-overlay-pressed);
	}
	/* As wide as the view and not the row, so that all of it is seen however far across the rest has gone. */
	tr:is(:has(> * > .open:focus-visible), [data-k-selection-row]:has(> .pick :global(input:focus-visible)))::before {
		content: '';
		position: sticky;
		inset-inline-start: 0;
		z-index: 3;
		box-sizing: border-box;
		grid-area: 1 / 1 / 2 / -1;
		width: 100cqi;
		margin-inline-end: -100cqi;
		border: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		pointer-events: none;
	}
	/* The ring is the row's. */
	tr[data-k-selection-row] > td.pick :global(input:focus-visible ~ *) {
		outline: none;
	}
</style>
