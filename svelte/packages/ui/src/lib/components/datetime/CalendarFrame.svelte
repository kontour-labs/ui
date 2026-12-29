<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { DayOfWeek, LocalDate } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';
	import type { DayDecoration } from './calendar-days.ts';
	import type { CalendarNavigationState } from './calendar-navigation.svelte.ts';
	import type { WeeksProps } from './ScrollingWeeks.svelte';

	/** What every picker of days takes, whatever it picks. */
	export interface CalendarPickerProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** Nothing can be chosen, and the weeks still scroll. */
		disabled?: boolean;
		/**
		 * Ringed, and what the button that goes back to it goes to. `currentDate()`
		 * is this device's. A server's may be a day out, so a page drawn on one is
		 * better given it, or left without until it is in the browser.
		 */
		today?: LocalDate | null;
		/** Whether a day can be chosen. One that can't stays where it is, greyed. */
		isDateSelectable?: (date: LocalDate) => boolean;
		/** What to draw on a day besides its number: a fare, a dot, a colour of its own. */
		decorationFor?: (date: LocalDate) => DayDecoration | null | undefined;
		/** Room in every week for a decoration's line. Yes, where there is a `decorationFor`; turn it off for one that only draws dots. */
		showDecorationLine?: boolean;
		/** The arrow back a month. The theme's chevron where it is left out, and none for `null`. */
		previousIcon?: IconSource | null;
		/** The arrow on a month. The theme's chevron where it is left out, and none for `null`. */
		nextIcon?: IconSource | null;
		/** The button back to `today`, which then flashes it. The theme's where it is left out, and none for `null`. */
		todayIcon?: IconSource | null;
		/** Makes the title a button, with this beside it, that opens wheels to choose any month and year: `theme.icons.chevronDown`. */
		chooserIcon?: IconSource | null;
		/** Which month is showing, for moving the picker from outside it. */
		navigation?: CalendarNavigationState;
		/** How dates are written. The theme's. */
		formats?: LocaleFormats;
		/** The first column. The formats' own, which is the reader's. */
		firstDayOfWeek?: DayOfWeek;
	}

	interface Props extends CalendarPickerProps, Pick<WeeksProps, 'isSelected' | 'onTap' | 'several' | 'range' | 'onDrag'> {
		navigation: CalendarNavigationState;
		formats: LocaleFormats;
		/** Under the weeks. */
		foot?: Snippet;
	}
</script>

<script lang="ts">
	import './calendar.css';
	import { onDestroy } from 'svelte';
	import Icon from '../../foundation/Icon.svelte';
	import Text from '../../foundation/Text.svelte';
	import { press } from '../../interaction/press.ts';
	import { sameMonth } from '../../locale/date-maths.ts';
	import Popover from '../../overlay/Popover.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { motion as tokens } from '../../theme/generated/tokens.ts';
	import IconButton from '../action/IconButton.svelte';
	import { startingOn } from './calendar-days.ts';
	import MonthAndYearWheels from './MonthAndYearWheels.svelte';
	import ScrollingWeeks from './ScrollingWeeks.svelte';

	const uid = $props.id();

	let {
		disabled = false,
		today = null,
		isDateSelectable = () => true,
		decorationFor,
		showDecorationLine = decorationFor !== undefined,
		previousIcon,
		nextIcon,
		todayIcon,
		chooserIcon = null,
		navigation,
		formats,
		firstDayOfWeek = formats.conventions.firstDayOfWeek,
		isSelected,
		onTap,
		several,
		range,
		onDrag,
		foot,
		class: className,
		...rest
	}: Props = $props();

	const theme = useTheme();
	const weekFormats = $derived(startingOn(formats, firstDayOfWeek));
	const title = $derived(formats.monthAndYear(navigation.visibleMonth));
	let choosing = $state(false);

	/** Whether today is being flashed. */
	let flash = $state(false);
	let flashing: ReturnType<typeof setTimeout> | undefined;
	onDestroy(() => clearTimeout(flashing));

	let frame: HTMLElement;
	function todayInView(): boolean {
		const day = frame.querySelector('[aria-current="date"]')?.getBoundingClientRect();
		const weeks = frame.querySelector('.k-calendar-weeks')?.getBoundingClientRect();
		return day !== undefined && weeks !== undefined && day.top >= weeks.top - 1 && day.bottom <= weeks.bottom + 1;
	}

	function toToday() {
		if (!today) return;
		// Once the weeks have scrolled there, if they have to.
		const after = sameMonth(today, navigation.visibleMonth) && todayInView() ? 0 : tokens.default;
		navigation.jumpTo(today);
		clearTimeout(flashing);
		flash = false;
		flashing = setTimeout(() => {
			flash = true;
			// Gone when it is done, or a day scrolled back to would flash again.
			flashing = setTimeout(() => (flash = false), 600);
		}, after);
	}
</script>

{#snippet arrow(icon: IconSource, turns: boolean, label: string, months: number)}
	<span class={['arrow', { turns }]}><IconButton {icon} size="small" aria-label={label} onclick={() => navigation.step(months)} /></span>
{/snippet}

<!--
The header of a picker over its weeks: the month, in the middle of the calendar and
not of what the buttons leave, and the ways to another. Not exported.
-->
<div {...rest} bind:this={frame} class={['k-calendar', 'frame', className]}>
	<div class="k-calendar-room">
		<div class="header">
			<div class="side">
				{#if previousIcon !== null}{@render arrow(previousIcon ?? theme.icons.chevronLeft, !previousIcon, theme.strings.previousMonth, -1)}{/if}
			</div>
			<!-- Said when it changes, since the weeks scroll without a word. -->
			<div class="title" aria-live="polite">
				{#if chooserIcon}
					<button
						type="button"
						class="chooser k-press k-focus-ring k-touch-target"
						aria-haspopup="dialog"
						aria-expanded={choosing}
						aria-describedby="{uid}-chooser"
						onclick={() => (choosing = true)}
						{@attach press}
					>
						<Text textStyle="titleMedium" maxLines={2} overflow="ellipsis">{title}</Text>
						<Icon icon={chooserIcon} size="var(--k-sizing-icon-small)" tint="contentMuted" />
					</button>
				{:else}
					<Text textStyle="titleMedium" maxLines={2} overflow="ellipsis">{title}</Text>
				{/if}
			</div>
			<div class="side end">
				{#if today && todayIcon !== null}
					<IconButton icon={todayIcon ?? theme.icons.today} size="small" aria-label={theme.strings.returnToToday} onclick={toToday} />
				{/if}
				{#if nextIcon !== null}{@render arrow(nextIcon ?? theme.icons.chevronRight, !nextIcon, theme.strings.nextMonth, 1)}{/if}
			</div>
			{#if chooserIcon}
				<span id="{uid}-chooser" hidden>{theme.strings.chooseMonthAndYear}</span>
				<Popover bind:visible={choosing} showArrow={false} aria-label={theme.strings.chooseMonthAndYear}>
					<MonthAndYearWheels initial={navigation.visibleMonth} {formats} onPick={(date) => navigation.jumpTo(date)} />
				</Popover>
			{/if}
		</div>
		{#key firstDayOfWeek}
			<ScrollingWeeks
				{navigation}
				formats={weekFormats}
				{disabled}
				{isDateSelectable}
				{today}
				{decorationFor}
				lined={showDecorationLine}
				{isSelected}
				{onTap}
				{several}
				{range}
				{onDrag}
				cuts={choosing}
				{flash}
			/>
		{/key}
		{@render foot?.()}
	</div>
</div>

<style>
	:where(.frame) {
		margin-inline: auto;
	}
	/* As wide as they are on both sides, or as near to it as leaves the title clear of the wider. */
	.header {
		display: grid;
		grid-template-columns: minmax(max-content, 1fr) minmax(0, auto) minmax(max-content, 1fr);
		align-items: center;
		min-height: var(--k-sizing-control-height-small);
	}
	.side {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
	}
	.end {
		justify-content: flex-end;
	}
	.arrow {
		display: contents;
	}
	.turns :global(svg) {
		scale: var(--k-direction, 1) 1;
	}
	.title {
		min-width: 0;
		text-align: center;
	}
	.chooser {
		--_height: 24px;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		box-sizing: border-box;
		max-width: 100%;
		min-height: var(--_height);
		margin-inline: 0;
		padding: 0 var(--k-spacing-xs);
		border: 0;
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		background: none;
		box-shadow: inset 0 0 0 calc(var(--k-sizing-border-width) * var(--k-high-contrast)) var(--k-colour-outline);
		color: inherit;
		text-align: center;
	}
</style>
