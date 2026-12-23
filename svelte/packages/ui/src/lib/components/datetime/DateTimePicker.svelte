<script lang="ts" module>
	import type { LocalDateTime } from '../../locale/date-time.ts';
	import type { CalendarPickerProps } from './CalendarFrame.svelte';

	export interface DateTimePickerProps extends CalendarPickerProps {
		/** The date and time chosen. `bind:value` keeps yours in step. */
		value: LocalDateTime;
		/** Hears every change: a day pressed, and every row a wheel passes. What should happen once is `onValueChangeFinished`'s. */
		onValueChange?: (value: LocalDateTime) => void;
		/** How many minutes apart the minutes are. Five makes sixty rows into twelve. */
		minuteStep?: number;
		/** Whether the hours and the minutes go round, as a clock does. The day stays as it is: that is the calendar's to change. */
		infinite?: boolean;
		/**
		 * The earliest that can be chosen. Days before its own can't be, and on its own
		 * the wheels stop at its time. On later days they are whole. A `value` before it
		 * is moved to it.
		 */
		earliest?: LocalDateTime | null;
		/** The latest, in the same way. */
		latest?: LocalDateTime | null;
		/** What the Now button turns to, the day with the time. The reader's own clock, where it is left out, and `null` for no button. */
		now?: (() => LocalDateTime) | null;
		/** A change has settled: a day was pressed, or a wheel has come to rest after the reader turned it. Your own change doesn't call it. */
		onValueChangeFinished?: () => void;
		/** Its name in a form, which is sent `2026-06-18T08:15`. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { plusDays, sameDate } from '../../locale/date-maths.ts';
	import type { LocalDate, LocalTime } from '../../locale/date-time.ts';
	import { styles } from '../../theme/css.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { onFormReset } from '../selection/native-input.ts';
	import { OwnNavigation } from './calendar-navigation.svelte.ts';
	import DatePicker from './DatePicker.svelte';
	import { at, currentDateTime, DateTimeBounds, isoDateTime, sameDateTime } from './date-times.ts';
	import TimeRow from './TimeRow.svelte';
	import TimeWheels from './TimeWheels.svelte';

	const theme = useTheme();

	let {
		value = $bindable(),
		onValueChange,
		disabled = false,
		today = null,
		isDateSelectable = () => true,
		decorationFor,
		showDecorationLine,
		previousIcon,
		nextIcon,
		todayIcon,
		chooserIcon,
		minuteStep = 1,
		infinite = true,
		earliest,
		latest,
		now = currentDateTime,
		navigation,
		formats = theme.formats,
		firstDayOfWeek,
		onValueChangeFinished,
		name,
		class: className,
		style,
		...rest
	}: DateTimePickerProps = $props();

	const own = new OwnNavigation(() => value);
	const shownMonth = $derived(navigation ?? own.state);
	const initial = untrack(() => value);

	// Each half changes its own part of whatever the value is by then: a day pressed
	// while the minutes are still settling keeps the minute they settle on.
	let working = untrack(() => value);
	$effect.pre(() => {
		working = value;
	});
	function change(next: LocalDateTime) {
		if (sameDateTime(next, working)) return;
		working = value = next;
		onValueChange?.(next);
	}

	const bounds = $derived(new DateTimeBounds(earliest, latest, minuteStep));
	const selectable = (day: LocalDate) => bounds.allowsDay(day) && isDateSelectable(day);
	// A value outside the bounds, or bounds that have moved past it.
	$effect(() => {
		const inside = bounds.clamp(value);
		untrack(() => change(inside));
	});

	/** The day Now was pressed on. Read once a press, for the wheels and the calendar alike. */
	let pressedOn: LocalDate | undefined;
	const readNow = $derived(
		now &&
			((): LocalTime => {
				const read = now();
				pressedOn = read;
				return read;
			}),
	);
	/** The day goes with the time, to tomorrow where that was past midnight, but only to one the calendar would let be chosen. */
	function dayOfNow(tomorrow: boolean): boolean {
		if (!pressedOn) return false;
		const next = plusDays(pressedOn, 1);
		const tookTomorrow = tomorrow && (sameDate(next, working) || selectable(next));
		const day = tookTomorrow ? next : pressedOn;
		if (!sameDate(day, working) && selectable(day)) {
			change(bounds.onItsDay(at(day, working)));
			shownMonth.jumpTo(day);
		}
		return tookTomorrow;
	}

	const halves = $derived(['h11', 'h12'].includes(formats.conventions.hourCycle));

	/** The narrowest its calendar is beside the wheels, a day being as wide as a week is tall, and the widest it ever is. */
	const [narrowest, widest] = [280, 308];
	/** Which way it is laid out. Until it has been measured, the stylesheet goes by what the wheels measure in the default type. */
	let layout = $state<'beside' | 'row'>();
	/** Both at their widest, which is how wide it would like to be. */
	let whole = $state<number>();
	const measured: Attachment<HTMLElement> = (pair) => {
		const wheels = pair.querySelector<HTMLElement>(':scope > .wheels')!;
		const watching = new ResizeObserver(() => {
			const needs = parseFloat(getComputedStyle(pair).columnGap) + parseFloat(getComputedStyle(wheels).width);
			whole = Math.ceil(widest + needs);
			layout = parseFloat(getComputedStyle(pair).width) + 0.01 >= narrowest + needs ? 'beside' : 'row';
		});
		watching.observe(pair);
		watching.observe(wheels);
		return () => watching.disconnect();
	};
	const midnight: LocalTime = { hour: 0, minute: 0 };
</script>

<!--
@component
Picks a date and a time of day, as one value: a `DatePicker` and a `TimePicker`
side by side.

```svelte
<DateTimePicker bind:value={leaveAt} {today} earliest={currentDateTime()} minuteStep={5} />
```

A day pressed keeps the time, and a wheel turned keeps the day. Where the two don't
fit across, the time is a row under the calendar instead, and pressing it opens the
wheels, which takes an `OverlayHost`. Only the width decides.
-->
{#snippet wheels()}
	<TimeWheels
		corrects={layout !== undefined}
		value={value}
		onChange={(time) => change(at(working, time))}
		earliest={bounds.earliestOn(value)}
		latest={bounds.latestOn(value)}
		{disabled}
		{minuteStep}
		{infinite}
		now={readNow}
		{formats}
		onFinished={onValueChangeFinished}
		onNow={dayOfNow}
		narrow
	/>
{/snippet}

<div
	{...rest}
	class={['picker', className]}
	style={styles({ '--_whole': whole && `${whole}px` }, style)}
	{@attach onFormReset(() => name && change(initial))}
>
	<div class="room">
		<div class="pair" data-layout={layout} data-halves={halves ? '' : undefined} {@attach measured}>
			<div class="date">
				<DatePicker
					value={value}
					onValueChange={(day) => {
						change(bounds.onItsDay(at(day, working)));
						onValueChangeFinished?.();
					}}
					{disabled}
					{today}
					isDateSelectable={selectable}
					{decorationFor}
					{showDecorationLine}
					{previousIcon}
					{nextIcon}
					{todayIcon}
					{chooserIcon}
					navigation={shownMonth}
					{formats}
					{firstDayOfWeek}
				/>
				{#if layout !== 'beside'}
					<div class="under"><TimeRow shown={formats.time(value)} {disabled} {wheels} /></div>
				{/if}
			</div>
			<!-- With no room for them they are still here, out of sight, to know when there is. They don't change then, so they cost nothing. -->
			<div class="wheels" inert={layout === 'row'}>
				{#if layout === 'row'}
					<TimeWheels value={midnight} onChange={() => {}} {disabled} {minuteStep} {infinite} now={now && (() => midnight)} {formats} narrow />
				{:else}
					<!-- Not yet known to be staying. Under the calendar, the time is as it was given until the wheels are opened. -->
					{@render wheels()}
				{/if}
			</div>
		</div>
	</div>
	{#if name}<input type="hidden" {name} {disabled} value={isoDateTime(value)} />{/if}
</div>

<style>
	:where(.picker) {
		margin-inline: auto;
	}
	.picker {
		box-sizing: border-box;
		width: 100%;
		max-width: var(--_whole, 480px);
	}
	/* What it holds goes by the room it has, and so can't ask for any. This does, and can do with less: see `calendar.css`. */
	.picker::before {
		content: '. .';
		display: block;
		height: 0;
		overflow: hidden;
		font-size: 0;
		line-height: 0;
		word-spacing: var(--_whole, 480px);
		visibility: hidden;
	}
	.room {
		container-type: inline-size;
	}
	.pair {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		column-gap: var(--k-spacing-xs);
	}
	.date {
		flex: 0 1 308px;
		min-width: 0;
	}
	.wheels {
		position: absolute;
		inset-block-start: 0;
		inset-inline-start: 0;
		width: max-content;
		height: 0;
		overflow: hidden;
		visibility: hidden;
	}
	.pair[data-layout='beside'] > .wheels {
		position: static;
		flex: none;
		height: auto;
		overflow: visible;
		visibility: visible;
	}
	@container (min-width: 390px) {
		.pair:not([data-layout], [data-halves]) {
			& > .wheels {
				position: static;
				flex: none;
				height: auto;
				overflow: visible;
				visibility: visible;
			}
			& .under {
				display: none;
			}
		}
	}
	@container (min-width: 453px) {
		.pair:not([data-layout]) {
			& > .wheels {
				position: static;
				flex: none;
				height: auto;
				overflow: visible;
				visibility: visible;
			}
			& .under {
				display: none;
			}
		}
	}
</style>
