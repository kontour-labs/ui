<!-- The wheels a `TimePicker` is, and a `DateTimePicker` has beside its calendar. -->
<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { LocalTime } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';

	export interface TimeWheelsProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		value: LocalTime;
		/** Every change, whichever row a wheel is passing. */
		onChange: (value: LocalTime) => void;
		disabled?: boolean;
		minuteStep?: number;
		infinite?: boolean;
		earliest?: LocalTime | null;
		latest?: LocalTime | null;
		now?: (() => LocalTime) | null;
		formats?: LocaleFormats;
		/** A wheel came to rest after the reader turned it, or they all reached Now. */
		onFinished?: () => void;
		/**
		 * Now was pressed, and whether the time it turns to is tomorrow's, for a date to
		 * go with it. It answers whether the date did: where it couldn't, Now is the last
		 * step of today, and not midnight at its start.
		 */
		onNow?: (tomorrow: boolean) => boolean;
		/** Wheels as wide as their numbers, and not 72px, to be beside a calendar on a phone. */
		narrow?: boolean;
		/** Whether a time they can't show is moved to one they can. Not by wheels that are only there to be measured. */
		corrects?: boolean;
		/** What a form sends it as. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { isoTime } from '../../locale/date-maths.ts';
	import Text from '../../foundation/Text.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import Button from '../action/Button.svelte';
	import { currentTime, nearestStep, passesPeriodChange, sameTime, TimeBounds } from './time-wheels.ts';
	import WheelDrum from './WheelDrum.svelte';

	const theme = useTheme();

	let {
		value,
		onChange,
		disabled = false,
		minuteStep = 1,
		infinite = true,
		earliest,
		latest,
		now = currentTime,
		formats = theme.formats,
		onFinished,
		onNow,
		narrow = false,
		corrects = true,
		name,
		class: className,
		...rest
	}: TimeWheelsProps = $props();

	$effect.pre(() => {
		if (!Number.isInteger(minuteStep) || minuteStep < 1 || minuteStep > 30) throw new Error(`minuteStep has to be from 1 to 30, and not ${minuteStep}.`);
	});

	const range = (from: number, to: number, step = 1) => Array.from({ length: Math.floor((to - from) / step) + 1 }, (_, at) => from + at * step);

	const bounds = $derived(new TimeBounds(earliest, latest, minuteStep));
	const cycle = $derived(formats.conventions.hourCycle);
	const halves = $derived(cycle === 'h12' || cycle === 'h11');
	/** The numbers the clock has. */
	const hours = $derived({ h23: range(0, 23), h12: range(1, 12), h11: range(0, 11), h24: range(1, 24) }[cycle]);
	const minutes = $derived(range(0, 59, minuteStep));
	const onClock = (hour: number) => {
		if (cycle === 'h24') return hour || 24;
		if (cycle === 'h23') return hour;
		return cycle === 'h12' ? hour % 12 || 12 : hour % 12;
	};

	const inside = $derived(bounds.clamp(value));
	const afternoon = $derived(inside.hour >= 12);
	// With bounds, a wheel has the rows they allow and no others, and its own end is
	// where it stops. The hours are in the day's order, so that they are one run.
	const boundedHours = $derived((halves ? (afternoon ? range(12, 23) : range(0, 11)) : range(0, 23)).filter((hour) => bounds.allowsHour(hour)));
	const hourRows = $derived(bounds.bounded ? boundedHours.map(onClock) : hours);
	const hourIndex = $derived(Math.max(0, bounds.bounded ? boundedHours.indexOf(inside.hour) : hours.indexOf(onClock(inside.hour))));
	const minuteRows = $derived(bounds.bounded ? minutes.filter((minute) => bounds.allows({ hour: inside.hour, minute })) : minutes);
	// Between two steps it is the one after, except past the last, where that is the next hour's.
	const minuteIndex = $derived.by(() => {
		const at = minuteRows.findIndex((minute) => minute >= inside.minute);
		return at < 0 ? minuteRows.length - 1 : at;
	});
	const shown = $derived<LocalTime>({ hour: inside.hour, minute: minuteRows[minuteIndex] ?? inside.minute });

	// One that has lost a row to a bound has an end, and doesn't go round.
	const hoursGoRound = $derived(infinite && !bounds.bounded);
	const minutesGoRound = $derived(infinite && minuteRows.length === minutes.length);

	/** As it was last reported. Two wheels turning in one frame each change a part of it. */
	let working = untrack(() => value);
	$effect.pre(() => {
		working = value;
	});

	function report(time: LocalTime) {
		const next = bounds.clamp(time);
		if (sameTime(next, working)) return;
		working = next;
		onChange(next);
	}
	function set({ hour = onClock(working.hour), minute = working.minute, pm = working.hour >= 12 }: { hour?: number; minute?: number; pm?: boolean }) {
		report({ hour: halves ? (hour % 12) + (pm ? 12 : 0) : hour % 24, minute });
	}

	// What can't be shown is put where it is shown: a time outside the bounds, which may
	// have moved past it, or between two steps.
	$effect(() => {
		if (!corrects) return;
		const [to, from] = [shown, value];
		untrack(() => {
			if (!sameTime(to, from)) report(to);
		});
	});

	function turnHour(index: number) {
		if (bounds.bounded) {
			const hour = boundedHours[index];
			if (hour !== undefined) report({ hour, minute: working.minute });
			return;
		}
		const pm = working.hour >= 12;
		// Past the end of the clock the half of the day goes with it: 11 PM on is 12 AM.
		// Now turns that wheel by itself.
		const flips = hoursGoRound && halves && !hourToNow && passesPeriodChange(hours, hours.indexOf(onClock(working.hour)), index);
		set({ hour: hours[index]!, pm: pm !== flips });
	}

	let hourWheel = $state<{ turnTo(index: number): Promise<boolean> }>();
	let minuteWheel = $state<{ turnTo(index: number): Promise<boolean> }>();
	let halfWheel = $state<{ turnTo(index: number): Promise<boolean> }>();
	/** Whether Now is what is turning the hours. */
	let hourToNow = false;
	let presses = 0;

	async function goToNow(read: () => LocalTime) {
		const press = ++presses;
		const { time, tomorrow } = nearestStep(read(), minuteStep);
		const went = onNow?.(tomorrow) ?? true;
		const target = bounds.clamp(tomorrow && !went ? { hour: 23, minute: minutes.at(-1)! } : time);
		const land = () => {
			report(target);
			onFinished?.();
		};
		// Put there and not turned: which rows a wheel with bounds has depends on the hour it is turning to.
		if (bounds.bounded) return land();
		hourToNow = true;
		const arrived = await Promise.all([
			hourWheel?.turnTo(Math.max(0, hours.indexOf(onClock(target.hour)))).then((there) => {
				if (press === presses) hourToNow = false;
				return there;
			}),
			minuteWheel?.turnTo(Math.max(0, minutes.indexOf(target.minute))),
			halfWheel?.turnTo(target.hour >= 12 ? 1 : 0),
		]);
		// Pressed again, or a finger took one of them on the way, and what it chose is the time.
		if (press !== presses || arrived.includes(false)) return;
		land();
	}

	// In the reader's own digits, and as their clock pads them: `09`, `9`, `٠٩`.
	const padded = (number: number) => formats.integer(number).padStart(2, formats.symbols.zeroDigit);
	const hourLabel = (hour: number) => (formats.timeLayout.hourPadded ? padded(hour) : formats.integer(hour));
	const periods = $derived([formats.dayPeriod({ hour: 0, minute: 0 }), formats.dayPeriod({ hour: 12, minute: 0 })]);
	const periodFirst = $derived(formats.timeLayout.parts.indexOf('dayPeriod') < formats.timeLayout.parts.indexOf('hour'));
	/** Every number there is, which the wheels are as wide as the widest of. */
	const numbers = $derived(narrow ? [...new Set([...hours.map(hourLabel), ...minutes.map(padded)])].join('\n') : '');
</script>

{#snippet half()}
	<div class="cell half">
		<span class="widest k-type-title-large" aria-hidden="true">{periods.join('\n')}</span>
		<WheelDrum
			bind:this={halfWheel}
			items={periods}
			selectedIndex={afternoon ? 1 : 0}
			onSelectedIndexChange={(index) => bounds.allowsHalf(index === 1) && set({ pm: index === 1 })}
			itemLabel={String}
			itemEnabled={(index) => bounds.allowsHalf(index === 1)}
			visibleItems={3}
			{disabled}
			aria-label={theme.strings.dayPeriod}
			onSettled={onFinished}
		/>
	</div>
{/snippet}

<div {...rest} class={['time', { narrow }, className]} data-disabled={disabled ? '' : undefined}>
	<div class="wheels">
		{#if halves && periodFirst}{@render half()}{/if}
		<!-- A clock's numbers are read left to right in every language. Only the half of the day goes with the line. -->
		<div class="clock" dir="ltr">
			<div class="cell">
				{#if narrow}<span class="widest k-type-title-large" aria-hidden="true">{numbers}</span>{/if}
				<!-- Another clock is another wheel, or it would keep its row, and 8 would be 9. -->
				{#key cycle}
					<WheelDrum
						bind:this={hourWheel}
						items={hourRows}
						selectedIndex={hourIndex}
						onSelectedIndexChange={turnHour}
						itemLabel={hourLabel}
						infinite={hoursGoRound}
						keepsItem
						{disabled}
						aria-label={theme.strings.hour}
						onSettled={onFinished}
					/>
				{/key}
			</div>
			<Text as="span" textStyle="headlineSmall" class="between" aria-hidden="true">{formats.timeLayout.separator}</Text>
			<div class="cell">
				{#if narrow}<span class="widest k-type-title-large" aria-hidden="true">{numbers}</span>{/if}
				<WheelDrum
					bind:this={minuteWheel}
					items={minuteRows}
					selectedIndex={minuteIndex}
					onSelectedIndexChange={(index) => minuteRows[index] !== undefined && set({ minute: minuteRows[index] })}
					itemLabel={padded}
					infinite={minutesGoRound}
					keepsItem
					{disabled}
					aria-label={theme.strings.minute}
					onSettled={onFinished}
				/>
			</div>
		</div>
		{#if halves && !periodFirst}{@render half()}{/if}
	</div>
	{#if now}
		<Button variant="ghost" size="small" {disabled} onclick={() => now && goToNow(now)}>{theme.strings.now}</Button>
	{/if}
	{#if name}<input type="hidden" {name} {disabled} value={isoTime(shown)} />{/if}
</div>

<style>
	.time {
		display: flex;
		flex-direction: column;
		align-items: center;
		width: 100%;
	}
	.wheels,
	.clock {
		display: flex;
		align-items: center;
		justify-content: center;
	}
	.clock .cell {
		width: 72px;
	}
	.time.narrow .cell {
		width: max-content;
		min-width: 0;
	}
	.time :global(.between) {
		color: var(--k-colour-content-muted);
	}
	.time[data-disabled] :global(.between) {
		color: var(--k-colour-content-disabled);
	}
	.half {
		min-width: 64px;
	}
	.half:first-child {
		margin-inline-end: var(--k-spacing-sm);
	}
	.half:last-child {
		margin-inline-start: var(--k-spacing-sm);
	}
	/* Every word there is, one to a line and taking no height, so that it is as wide as the widest. */
	.widest {
		display: block;
		height: 0;
		padding-inline: 12px;
		overflow: hidden;
		visibility: hidden;
		white-space: pre;
	}
</style>
