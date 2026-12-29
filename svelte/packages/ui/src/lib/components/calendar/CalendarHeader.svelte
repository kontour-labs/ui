<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { EventCalendarState } from './event-calendar-state.svelte.ts';
	import type { CalendarSwitcher, CalendarView } from './periods.ts';

	export interface CalendarHeaderProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The calendar's own, which it names, moves and changes the view of. */
		state: EventCalendarState;
		/** Which views it can be switched to. Those of them that the calendar offers, and with one or none there is no switcher. */
		views?: readonly CalendarView[];
		/** The views side by side, or behind a button that names the one there is. Side by side becomes the button where there isn't room. */
		switcher?: CalendarSwitcher;
		/** The glyph of the button that goes back a day, a week or whatever is showing. */
		previousIcon?: IconSource;
		/** The glyph of the button that goes on by one. */
		nextIcon?: IconSource;
		/** The glyph of the button that comes back to today. */
		todayIcon?: IconSource;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import DropdownMenu from '../../overlay/DropdownMenu.svelte';
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';
	import IconButton from '../action/IconButton.svelte';
	import SegmentedControl from '../selection/SegmentedControl.svelte';
	import { insideCalendar } from './event-calendar-state.svelte.ts';
	import { periodTitle, stepNames, viewName } from './event-words.ts';
	import { allViews } from './periods.ts';

	let { state: held, views = allViews, switcher = 'segmented', previousIcon, nextIcon, todayIcon, class: className, ...rest }: CalendarHeaderProps = $props();

	const calendar = $derived(insideCalendar(held));
	const theme = useTheme();
	const title = $derived(periodTitle(calendar, theme.formats, theme.strings));
	const steps = $derived(stepNames(calendar, theme.strings));
	const shown = $derived(views.filter((it) => calendar.views.includes(it)));
	const nameOf = (view: CalendarView) => viewName(view, theme.strings);

	let open = $state(false);
	/** Whether the names are too long to be side by side, in this language and at this size of type. */
	let cramped = $state(false);
	const besideTitle = 480;
	const measures: Attachment<HTMLElement> = (element) => {
		const names = element.querySelector<HTMLElement>('.probe');
		if (!names) return;
		const measure = () => {
			const { width } = element.getBoundingClientRect();
			cramped = names.offsetWidth * shown.length > (width >= 760 ? besideTitle : width);
		};
		const watching = new ResizeObserver(measure);
		watching.observe(element);
		watching.observe(names);
		return () => watching.disconnect();
	};
</script>

<!--
@component
An `EventCalendar`'s own header: what it is showing, the ways to what is before and
after it and back to today, and a switcher of its views. Give it to `header` to
change it, or put it anywhere else with the same state.

```svelte
<EventCalendar {state} {events}>
	{#snippet header(state)}
		<CalendarHeader {state} switcher="dropdown" views={['day', 'week', 'month']} />
	{/snippet}
</EventCalendar>
```
-->
<div {...rest} class={['header', className]} {@attach measures}>
	<div class="row" data-switcher={shown.length < 2 ? undefined : switcher === 'dropdown' || cramped ? 'dropdown' : 'segmented'} data-views={shown.length}>
		<!-- Said as it changes, whichever way it was changed. -->
		<div class="title k-type-title-medium" role="heading" aria-level="2" aria-live="polite">{title}</div>
		<div class="arrows">
			<span class={{ turns: !previousIcon }}><IconButton icon={previousIcon ?? theme.icons.chevronLeft} aria-label={steps[0]} onclick={() => calendar.step(-1)} /></span>
			<IconButton icon={todayIcon ?? theme.icons.today} aria-label={theme.strings.returnToToday} disabled={!calendar.today} onclick={() => calendar.showToday()} />
			<span class={{ turns: !nextIcon }}><IconButton icon={nextIcon ?? theme.icons.chevronRight} aria-label={steps[1]} onclick={() => calendar.step(1)} /></span>
		</div>
		{#if shown.length > 1}
			<!-- Both, and the stylesheet has the one there is room for, so that the first page drawn is right. -->
			<div class="segments">
				<SegmentedControl
					options={shown}
					value={calendar.view}
					onValueChange={(view) => calendar.show(view)}
					optionLabel={nameOf}
					aria-label={theme.strings.chooseView}
				/>
			</div>
			<span class="menu">
				<Button variant="secondary" size="small" aria-haspopup="menu" aria-expanded={open} title={theme.strings.chooseView} onclick={() => (open = true)}>
					{nameOf(calendar.view)}
					<Icon icon={theme.icons.chevronDown} />
				</Button>
				<DropdownMenu bind:visible={open} alignment="end" aria-label={theme.strings.chooseView}>
					{#each shown as view (view)}
						<MenuItem label={nameOf(view)} selected={view === calendar.view} onclick={() => calendar.show(view)} />
					{/each}
				</DropdownMenu>
			</span>
			<span class="probe" aria-hidden="true">{#each shown as view (view)}<span>{nameOf(view)}</span>{/each}</span>
		{/if}
	</div>
</div>

<style>
	.header {
		position: relative;
		flex: none;
		min-width: 0;
		container-type: inline-size;
	}
	.row {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--k-spacing-xs) 0;
		padding-bottom: var(--k-spacing-sm);
	}
	.title {
		flex: 1 1 0;
		min-width: 0;
		padding-inline: var(--k-spacing-xs);
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
	.arrows {
		flex: none;
		display: flex;
		align-items: center;
	}
	.turns :global(svg) {
		scale: var(--k-direction, 1) 1;
	}
	.segments {
		flex: 1 0 100%;
		min-width: 0;
	}
	.menu {
		display: none;
	}
	[data-switcher='dropdown'] > .segments {
		display: none;
	}
	[data-switcher='dropdown'] > .menu {
		display: inline-flex;
	}
	/* Less than 72 pixels a view, which is a word and some room, and it is the button. */
	@container (width < 144px) {
		[data-views='2'] > .segments {
			display: none;
		}
		[data-views='2'] > .menu {
			display: inline-flex;
		}
	}
	@container (width < 216px) {
		[data-views='3'] > .segments {
			display: none;
		}
		[data-views='3'] > .menu {
			display: inline-flex;
		}
	}
	@container (width < 288px) {
		[data-views='4'] > .segments {
			display: none;
		}
		[data-views='4'] > .menu {
			display: inline-flex;
		}
	}
	@container (width < 360px) {
		[data-views='5'] > .segments {
			display: none;
		}
		[data-views='5'] > .menu {
			display: inline-flex;
		}
	}
	@container (width < 432px) {
		[data-views='6'] > .segments {
			display: none;
		}
		[data-views='6'] > .menu {
			display: inline-flex;
		}
	}
	.row > .segments,
	.row > .menu {
		order: 2;
	}
	.menu {
		margin-inline-start: var(--k-spacing-xs);
	}
	/* The button is beside the arrows where there is room, and otherwise under the title. */
	@container (width < 380px) {
		.row::before {
			content: '';
			order: 1;
			flex: 1 0 100%;
			margin-top: calc(var(--k-spacing-xs) * -1);
		}
		.menu {
			margin-inline-start: 0;
		}
	}
	@container (width >= 760px) {
		.segments {
			flex: none;
			width: 480px;
			margin-inline-start: var(--k-spacing-sm);
		}
	}
	/* The widest name, with a segment's room round it. */
	.probe {
		position: absolute;
		inset: 0 auto auto 0;
		display: grid;
		padding-inline: var(--k-spacing-sm);
		visibility: hidden;
		pointer-events: none;
		white-space: nowrap;
		font: var(--k-type-label-medium-weight) var(--k-type-label-medium-size) / 0 var(--k-type-label-medium-family);
	}
	.probe > span {
		grid-area: 1 / 1;
	}
</style>
